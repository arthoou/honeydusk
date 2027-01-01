package honeydusk.compat;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.VertexFormat;
import honeydusk.Honeydusk;
import honeydusk.gpu.BlendFunction;
import honeydusk.gpu.GpuBuffer;
import honeydusk.gpu.GpuFence;
import honeydusk.gpu.Gpu;
import honeydusk.gpu.RenderPipeline;
import honeydusk.gpu.Std140Builder;
import honeydusk.gpu.TextureFormat;
import honeydusk.gpu.UniformType;
import honeydusk.render.CloudTiles;
import honeydusk.render.SkySight;
import honeydusk.shader.CloudShader;
import honeydusk.visuals.Atmosphere;
import honeydusk.visuals.CloudLayers;
import honeydusk.visuals.Storm;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.Optional;
import java.util.OptionalDouble;
import java.util.OptionalInt;
import net.minecraft.client.CloudStatus;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.util.Mth;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector4f;

// The clouds as 1.21.2 and later draw them (cells of the cloud map, 12 by 4 by 12 blocks, whose faces go to the card as
// three bytes each), for 1.21.1, with what Honeydusk changes in them written in: the layers above, a storm's deeper and
// lower clouds, the colour of the air, the light of a low sun, Honeydusk's own tiling of the faces and the stroke round them.
public final class CloudRenderer implements CloudLayers.Layer {
    public static final RenderPipeline CLOUDS = pipeline("pipeline/clouds", true);
    public static final RenderPipeline FLAT_CLOUDS = pipeline("pipeline/flat_clouds", false);
    private static final ResourceLocation TEXTURE = ResourceLocation.withDefaultNamespace("textures/environment/clouds.png");
    private static final float CELL = 12.0f, DEPTH = 4.0f;
    private static final double NORTH = 3.96;
    private static final float SPEED = 0.03f;
    private static final float STROKE_REACH = 640.0f;
    private static final CloudRenderer MAIN = new CloudRenderer();

    public record TextureData(long[] cells, int width, int height) {}

    private enum RelativeCameraPos { ABOVE_CLOUDS, INSIDE_CLOUDS, BELOW_CLOUDS }

    private static RenderPipeline pipeline(String location, boolean cull) {
        return RenderPipeline.builder().withLocation(location).withVertexShader("core/rendertype_clouds").withFragmentShader("core/rendertype_clouds")
                .withBlend(BlendFunction.TRANSLUCENT).withVertexFormat(Gpu.EMPTY_FORMAT, VertexFormat.Mode.QUADS).withCull(cull)
                .withUniform("DynamicTransforms", UniformType.UNIFORM_BUFFER).withUniform("Projection", UniformType.UNIFORM_BUFFER)
                .withUniform("Fog", UniformType.UNIFORM_BUFFER).withUniform("CloudInfo", UniformType.UNIFORM_BUFFER)
                .withUniform("CloudFaces", UniformType.TEXEL_BUFFER, TextureFormat.RED8I).build();
    }

    // the faces, in three buffers taken in turn so that one is never written while the card still reads it
    private final GpuBuffer[] faces = new GpuBuffer[3];
    private final GpuFence[] read = new GpuFence[3];
    private int current;
    private long faceBytes;
    private TextureData texture;
    private int quadCount, prevCellX = Integer.MIN_VALUE, prevCellZ = Integer.MIN_VALUE;
    private RelativeCameraPos prevRelative;
    private CloudStatus prevType;
    private boolean needsRebuild = true;

    // the layer this renderer draws, none on the renderer of the main clouds
    private CloudLayers.Spec spec;
    private CloudRenderer[] upper;
    private Optional<?> map = Optional.empty();
    private int range = -1, tintedColor;
    private float atX, atY, atZ, sizeX = CELL, sizeY = DEPTH, sizeZ = CELL;
    private GpuBuffer strokeInfo;
    private final CloudTiles tiles = new CloudTiles();
    private int middleX, middleZ;
    private final ByteBuffer info = ByteBuffer.allocateDirect(48).order(ByteOrder.nativeOrder());
    private final ByteBuffer strokeData = ByteBuffer.allocateDirect(48).order(ByteOrder.nativeOrder());

    public static CloudRenderer main() { return MAIN; }

    @Override public void honeydusk$spec(CloudLayers.Spec spec) { this.spec = spec; }

    @Override
    @SuppressWarnings("unchecked")
    public void honeydusk$map(Optional<?> map, ResourceManager resources, ProfilerFiller profiler) {
        this.map = map;
        texture = ((Optional<TextureData>) map).orElse(null);
        needsRebuild = true;
        if (upper != null) for (var layer : upper) layer.honeydusk$map(map, resources, profiler);
    }

    // the cloud map read anew with the resources: each cell its colour and which of its four sides border on open sky
    public static void reload(ResourceManager resources) {
        Optional<TextureData> data = Optional.empty();
        try (var stream = resources.open(TEXTURE); var image = NativeImage.read(stream)) {
            int width = image.getWidth(), height = image.getHeight();
            long[] cells = new long[width * height];
            for (int z = 0; z < height; z++) {
                for (int x = 0; x < width; x++) {
                    int color = Pixels.get(image, x, z);
                    if (empty(color)) continue;
                    boolean north = empty(Pixels.get(image, x, Math.floorMod(z - 1, height))), east = empty(Pixels.get(image, Math.floorMod(x + 1, width), z));
                    boolean south = empty(Pixels.get(image, x, Math.floorMod(z + 1, height))), west = empty(Pixels.get(image, Math.floorMod(x - 1, width), z));
                    cells[x + z * width] = (long) color << 4 | (north ? 1 : 0) << 3 | (east ? 1 : 0) << 2 | (south ? 1 : 0) << 1 | (west ? 1 : 0);
                }
            }
            data = Optional.of(new TextureData(cells, width, height));
        } catch (java.io.IOException | RuntimeException unreadable) {
            Honeydusk.LOG.error("Honeydusk could not read the cloud map: {}", unreadable.toString());
        }
        MAIN.honeydusk$map(data, resources, net.minecraft.util.profiling.InactiveProfiler.INSTANCE);
    }

    private static boolean empty(int color) { return (color >>> 24) < 10; }

    // the bytes the faces of so many cells round the camera can take at most
    private static int sizeFor(int radius) {
        int cells = (radius + 1) * 2 * (radius + 1) * 2 / 2;
        return (cells * 4 + 54) * 3;
    }

    private int range() {
        if (range >= 0) return range;
        return cloudRange();
    }

    // A cloud bank can be higher than the entire terrain draw distance. Keep the fade inside the far plane.
    public static int cloudRange() {
        int chunks = Minecraft.getInstance().options.getEffectiveRenderDistance();
        return Math.min(chunks * 4, Math.max(32, chunks));
    }

    private float depth() { return spec != null ? spec.depth() : CloudLayers.on() ? DEPTH + Storm.deeper() : DEPTH; }

    // the main clouds and the layers above them
    public void render(int color, CloudStatus status, float height, Vec3 camera, long ticks, float partialTick) {
        if (spec == null) camera = layers(camera, color, height, ticks, partialTick);
        if (CloudLayers.on()) {
            if (tiles.turned(Atmosphere.lightEast()) && spec == null) needsRebuild = true;
            if (spec == null) height -= Storm.sunk();
        }
        if (texture == null) return;
        int radius = Mth.ceil(range() * 16 / CELL);
        int size = sizeFor(radius);
        if (faceBytes != size) {
            for (int at = 0; at < 3; at++) {
                if (faces[at] != null) faces[at].close();
                faces[at] = Gpu.device().createBuffer(() -> "Honeydusk cloud faces", GpuBuffer.USAGE_MAP_WRITE | GpuBuffer.USAGE_UNIFORM_TEXEL_BUFFER, size);
            }
            faceBytes = size;
            needsRebuild = true;
        }
        float below = height - (float) camera.y, above = below + depth();
        var relative = above < 0.0f ? RelativeCameraPos.ABOVE_CLOUDS : below > 0.0f ? RelativeCameraPos.BELOW_CLOUDS : RelativeCameraPos.INSIDE_CLOUDS;
        float drift = (float) (ticks % (texture.width() * 400L)) + partialTick;
        double x = camera.x + drift * SPEED, z = camera.z + NORTH;
        double wide = texture.width() * (double) CELL, deep = texture.height() * (double) CELL;
        x -= Mth.floor(x / wide) * wide;
        z -= Mth.floor(z / deep) * deep;
        int cellX = Mth.floor(x / CELL), cellZ = Mth.floor(z / CELL);
        float insideX = (float) (x - cellX * CELL), insideZ = (float) (z - cellZ * CELL);
        boolean fancy = status == CloudStatus.FANCY;
        var pipeline = fancy ? CLOUDS : FLAT_CLOUDS;
        if (needsRebuild || cellX != prevCellX || cellZ != prevCellZ || relative != prevRelative || status != prevType) {
            needsRebuild = false;
            prevCellX = cellX;
            prevCellZ = cellZ;
            prevRelative = relative;
            prevType = status;
            current = (current + 1) % 3;
            if (read[current] != null) {
                while (!read[current].awaitCompletion(1_000_000_000L)) Thread.onSpinWait();
                read[current] = null;
            }
            try (var view = Gpu.device().createCommandEncoder().mapBuffer(faces[current], false, true)) {
                var data = view.data();
                middleX = cellX;
                middleZ = cellZ;
                tiles.lay(radius, !fancy, data, texture.cells(), texture.width(), texture.height(), cellX, cellZ, relative.name());
                quadCount = data.position() / 3;
            }
        }
        if (quadCount == 0) return;
        tintedColor = CloudLayers.on() ? Atmosphere.cloudColor(color, spec == null ? 1.0f : spec.alpha() * honeydusk.budget.Steady.clouds()) : color;
        atX = spec == null ? -insideX : -insideX * spec.cell() / CELL;
        atY = below;
        atZ = spec == null ? -insideZ : -insideZ * spec.cell() / CELL;
        sizeX = spec == null ? CELL : spec.cell();
        sizeY = depth();
        sizeZ = spec == null ? CELL : -spec.cell();
        info.clear();
        // the light of the low sun goes into the gaps the block's layout leaves
        Atmosphere.cloudlight(info);
        Std140Builder.intoBuffer(info).putVec4(ARGB.vector4fFromARGB32(tintedColor)).putVec3(atX, atY, atZ)
                .putVec3(CloudShader.placed(sizeX, middleX), sizeY, CloudShader.placed(sizeZ, middleZ));
        info.position(0).limit(48);
        var cloudInfo = Gpu.dynamicUniforms().write(info);
        var transform = Gpu.dynamicUniforms().writeTransform(RenderSystem.getModelViewMatrix(), new Vector4f(1.0f, 1.0f, 1.0f, 1.0f), new Vector3f(), new Matrix4f());
        var game = Minecraft.getInstance();
        var clouds = game.levelRenderer.getCloudsTarget();
        var target = clouds != null ? clouds : game.getMainRenderTarget();
        var indices = Gpu.sequential(VertexFormat.Mode.QUADS);
        try (var pass = Gpu.device().createCommandEncoder().createRenderPass(() -> "Clouds", Gpu.color(target), OptionalInt.empty(), Gpu.depth(target), OptionalDouble.empty())) {
            pass.setPipeline(pipeline);
            Gpu.bindDefaultUniforms(pass);
            pass.setUniform("DynamicTransforms", transform);
            pass.setIndexBuffer(indices.getBuffer(6 * quadCount), indices.type());
            pass.setUniform("CloudInfo", cloudInfo);
            pass.setUniform("CloudFaces", faces[current]);
            tiles.draw(pass, RenderSystem.getModelViewStack(), atX, atY, atZ, sizeX, sizeY, Math.abs(sizeZ), Float.MAX_VALUE);
        }
        stroke(status);
        read[current] = Gpu.device().createCommandEncoder().createFence();
    }

    // the layers above the main clouds are drawn first; the main clouds move on at their own pace
    private Vec3 layers(Vec3 camera, int color, float height, long ticks, float partialTick) {
        int reach = range();
        honeydusk.visuals.CloudShadows.note(camera.x + (ticks % 1228800L + (double) partialTick) * SPEED + (CloudLayers.on() ? CloudLayers.ahead(ticks + (double) partialTick, SPEED) : 0.0),
                camera.z + NORTH, height);
        if (!CloudLayers.on()) return camera;
        if (SkySight.cloudless()) return new Vec3(camera.x + CloudLayers.ahead(ticks + (double) partialTick, SPEED), camera.y, camera.z);
        if (upper == null || upper.length != CloudLayers.upper().length) {
            if (upper != null) for (var layer : upper) layer.close();
            upper = new CloudRenderer[CloudLayers.upper().length];
            for (int index = 0; index < upper.length; index++) {
                var layer = new CloudRenderer();
                layer.honeydusk$spec(CloudLayers.upper()[index]);
                layer.honeydusk$map(map, Minecraft.getInstance().getResourceManager(), net.minecraft.util.profiling.InactiveProfiler.INSTANCE);
                upper[index] = layer;
            }
        }
        double time = CloudLayers.time(ticks + (double) partialTick);
        for (int index = 0; index < upper.length; index++) {
            var layer = CloudLayers.upper()[index];
            double x = ((camera.x + time * layer.speed()) / layer.cell() + layer.shiftX()) * CELL;
            double z = ((camera.z + time * layer.drift()) / layer.cell() + 0.33 + layer.shiftZ()) * CELL - NORTH;
            upper[index].range = Mth.clamp(Math.round(reach * CELL / layer.cell()), 1, Mth.ceil(CloudShader.REACH / 16.0f * CELL / layer.cell()));
            upper[index].render(color, CloudStatus.FAST, height + layer.lift(), new Vec3(x, camera.y, z), 0L, 0.0f);
        }
        return new Vec3(camera.x + CloudLayers.ahead(ticks + (double) partialTick, SPEED), camera.y, camera.z);
    }

    // the dark line round fancy clouds
    private void stroke(CloudStatus status) {
        if (!CloudLayers.on() || !Atmosphere.strokes() || SkySight.cloudless() || status != CloudStatus.FANCY) return;
        var device = Gpu.device();
        if (strokeInfo == null) strokeInfo = device.createBuffer(() -> "Honeydusk cloud stroke", GpuBuffer.USAGE_UNIFORM | GpuBuffer.USAGE_COPY_DST, 48L);
        var data = strokeData.clear();
        Std140Builder.intoBuffer(data).putVec4(ARGB.vector4fFromARGB32(Atmosphere.cloudStroke(tintedColor))).putVec3(atX, atY, atZ)
                .putVec3(CloudShader.placed(sizeX, middleX), -sizeY, CloudShader.placed(sizeZ, middleZ));
        data.position(0).limit(48);
        device.createCommandEncoder().writeToBuffer(strokeInfo.slice(), data);
        var game = Minecraft.getInstance();
        var clouds = game.levelRenderer.getCloudsTarget();
        var target = clouds != null ? clouds : game.getMainRenderTarget();
        var indices = Gpu.sequential(VertexFormat.Mode.QUADS);
        var transform = Gpu.dynamicUniforms().writeTransform(RenderSystem.getModelViewMatrix(), new Vector4f(1.0f, 1.0f, 1.0f, 1.0f), new Vector3f(), new Matrix4f());
        try (var pass = device.createCommandEncoder().createRenderPass(() -> "Honeydusk cloud stroke", Gpu.color(target), OptionalInt.empty(), Gpu.depth(target), OptionalDouble.empty())) {
            pass.setPipeline(CLOUDS);
            Gpu.bindDefaultUniforms(pass);
            pass.setUniform("DynamicTransforms", transform);
            pass.setIndexBuffer(indices.getBuffer(quadCount * 6), indices.type());
            pass.setUniform("CloudInfo", strokeInfo);
            pass.setUniform("CloudFaces", faces[current]);
            tiles.draw(pass, RenderSystem.getModelViewStack(), atX, atY, atZ, sizeX, sizeY, Math.abs(sizeZ), STROKE_REACH);
        }
    }

    public void close() {
        if (upper != null) for (var layer : upper) layer.close();
        upper = null;
        for (int at = 0; at < 3; at++) {
            if (faces[at] != null) faces[at].close();
            faces[at] = null;
            if (read[at] != null) read[at].close();
            read[at] = null;
        }
        faceBytes = 0;
        if (strokeInfo != null) strokeInfo.close();
        strokeInfo = null;
    }
}
