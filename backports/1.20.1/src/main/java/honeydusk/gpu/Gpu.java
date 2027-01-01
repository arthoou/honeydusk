package honeydusk.gpu;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.shaders.FogShape;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.VertexFormat;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Supplier;
import net.minecraft.client.Minecraft;
import org.joml.Vector3f;
import org.lwjgl.opengl.GL;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL13;
import org.lwjgl.opengl.GL30;
import org.lwjgl.opengl.GL31;
import org.lwjgl.opengl.KHRDebug;
import org.lwjgl.system.MemoryStack;

// The entry to honeydusk.gpu, standing where RenderSystem.getDevice() and its helpers stand from 1.21.5 on.
public final class Gpu {
    // a vertex format with nothing in it, for draws whose shader makes its own corners
    public static final VertexFormat EMPTY_FORMAT = new VertexFormat(com.google.common.collect.ImmutableMap.of());

    public static final class Caps {
        public final boolean bufferStorage, directAccess, attribBinding, anisotropy, debugLabels, copyImage;

        Caps() {
            var caps = GL.getCapabilities();
            directAccess = caps.OpenGL45 || caps.GL_ARB_direct_state_access;
            bufferStorage = caps.OpenGL44 || caps.GL_ARB_buffer_storage;
            attribBinding = caps.OpenGL43 || caps.GL_ARB_vertex_attrib_binding;
            anisotropy = caps.GL_EXT_texture_filter_anisotropic || caps.OpenGL46;
            debugLabels = Boolean.getBoolean("honeydusk.gl.labels") && (caps.OpenGL43 || caps.GL_KHR_debug);
            copyImage = caps.OpenGL43 || caps.GL_ARB_copy_image;
        }
    }

    private static Caps caps;
    private static GlDevice device;
    private static final SamplerCache SAMPLERS = new SamplerCache();
    private static DynamicUniforms dynamic;
    private static final Map<VertexFormat.Mode, SequentialBuffer> SEQUENTIAL = new EnumMap<>(VertexFormat.Mode.class);
    private static final Map<String, Integer> BLOCKS = new HashMap<>(Map.of("Projection", 0, "Fog", 1, "Globals", 2, "Lighting", 3, "DynamicTransforms", 4, "ChunkSection", 5));
    private static final Map<Integer, GlTextureView> WRAPPED = new HashMap<>();
    private static final Map<GpuTexture, GpuTextureView> VIEWS = new HashMap<>();
    private static final java.util.List<RenderPipeline> MADE = new java.util.ArrayList<>();
    private static int alignment = -1, emptyArray = -1;
    // a fog or projection set for the draws that follow, in place of the game's own
    private static GpuBufferSlice fog, projection;

    private Gpu() {}

    public static Caps caps() {
        if (caps == null) caps = new Caps();
        return caps;
    }

    public static GpuDevice device() {
        if (device == null) device = new GlDevice();
        return device;
    }

    public static SamplerCache samplers() { return SAMPLERS; }

    public static DynamicUniforms dynamicUniforms() {
        if (dynamic == null) dynamic = new DynamicUniforms();
        return dynamic;
    }

    public static SequentialBuffer sequential(VertexFormat.Mode mode) { return SEQUENTIAL.computeIfAbsent(mode, SequentialBuffer::new); }

    static synchronized int blockBinding(String name) {
        return BLOCKS.computeIfAbsent(name, k -> BLOCKS.size());
    }

    static int uniformAlignment() {
        if (alignment < 0) alignment = Math.max(16, GL11.glGetInteger(GL31.GL_UNIFORM_BUFFER_OFFSET_ALIGNMENT));
        return alignment;
    }

    static int mode(VertexFormat.Mode mode) { return mode.asGLMode; }

    static int emptyArray() {
        if (emptyArray < 0) emptyArray = GL30.glGenVertexArrays();
        return emptyArray;
    }

    static void label(int type, int id, Supplier<String> label) {
        if (caps().debugLabels) KHRDebug.glObjectLabel(type, id, label.get());
    }

    static void stateTouched() {}

    // after a pass: the game's shader and immediate-draw caches must not think its program or arrays are still bound
    static void restoreGameState() {
        GlStateManager._glUseProgram(0);
        honeydusk.mixin.ShaderInstanceAccess.honeydusk$lastProgram(-1);
        honeydusk.mixin.ShaderInstanceAccess.honeydusk$lastShader(null);
        BufferUploader.invalidate();
        GlStateManager._activeTexture(GL13.GL_TEXTURE0);
    }

    static void clearPrograms() {
        for (var pipeline : MADE) {
            if (pipeline.program != null) pipeline.program.close();
            pipeline.program = null;
            pipeline.failed = false;
        }
    }

    static void made(RenderPipeline pipeline) { MADE.add(pipeline); }

    private static final Map<Long, Integer> TEXELS = new HashMap<>();

    // the buffer texture that reads a buffer in a format, made once for each
    static int texelTexture(GlBuffer buffer, TextureFormat format) {
        long key = (long) buffer.handle << 8 | format.ordinal();
        return TEXELS.computeIfAbsent(key, k -> {
            int id = GL11.glGenTextures();
            GL11.glBindTexture(GL31.GL_TEXTURE_BUFFER, id);
            GL31.glTexBuffer(GL31.GL_TEXTURE_BUFFER, format.internal, buffer.handle);
            return id;
        });
    }

    // a buffer went away, and the textures that read it with it
    static void forgetTexels(GlBuffer buffer) {
        TEXELS.entrySet().removeIf(entry -> {
            if (entry.getKey() >> 8 != buffer.handle) return false;
            GL11.glDeleteTextures(entry.getValue());
            return true;
        });
    }

    // a full view of a texture, made once
    public static GpuTextureView view(GpuTexture texture) { return VIEWS.computeIfAbsent(texture, t -> device().createTextureView(t)); }

    static void forgetView(GlTexture texture) {
        var view = VIEWS.remove(texture);
        if (view != null) view.close();
    }

    // A resize can reuse the same GL name while our FBO still points at the old storage.
    // Close the borrowed wrapper and its attachments before Minecraft deletes the texture.
    public static void releaseWrappedTexture(int id) {
        var view = WRAPPED.remove(id);
        if (view == null) return;
        view.close();
        view.gl().close();
    }

    public static GlTextureView wrapped(int id, String label, TextureFormat format, int width, int height) {
        var known = WRAPPED.get(id);
        if (known != null && known.texture().getWidth(0) == width && known.texture().getHeight(0) == height && known.texture().getFormat() == format) return known;
        if (known != null) releaseWrappedTexture(id);
        var view = new GlTextureView(GlTexture.wrap(id, label, format, width, height), 0, 1);
        WRAPPED.put(id, view);
        return view;
    }

    // a texture of the game (an atlas, a picture) by its id, with the size OpenGL gives its first level, asked once
    public static GpuTextureView texture(int id) {
        var known = WRAPPED.get(id);
        if (known != null) return known;
        GlStateManager._bindTexture(id);
        int width = GL11.glGetTexLevelParameteri(GL11.GL_TEXTURE_2D, 0, GL11.GL_TEXTURE_WIDTH);
        int height = GL11.glGetTexLevelParameteri(GL11.GL_TEXTURE_2D, 0, GL11.GL_TEXTURE_HEIGHT);
        return wrapped(id, "texture " + id, TextureFormat.RGBA8, Math.max(1, width), Math.max(1, height));
    }

    // the colour and depth of one of the game's render targets, as views of honeydusk.gpu
    public static GpuTextureView color(RenderTarget target) {
        return wrapped(target.getColorTextureId(), "colour of a render target", TextureFormat.RGBA8, target.width, target.height);
    }

    public static GpuTextureView depth(RenderTarget target) {
        return target.useDepth ? wrapped(target.getDepthTextureId(), "depth of a render target", TextureFormat.DEPTH32, target.width, target.height) : null;
    }

    public static void setShaderFog(GpuBufferSlice slice) { fog = slice; }

    // the fog of the frame as Honeydusk worked it out (honeydusk.mixin.FogRendererMixin); without it the game's own is used
    private static honeydusk.compat.state.FogData gameFog;
    private static org.joml.Vector4f gameFogColor;

    public static void setGameFog(honeydusk.compat.state.FogData data, org.joml.Vector4f color) {
        gameFog = data;
        gameFogColor = color;
    }

    public static void setProjection(GpuBufferSlice slice) { projection = slice; }

    // what 1.21.5 and later bind before any draw: the projection, the fog, the shared values and the light directions
    public static void bindDefaultUniforms(RenderPass pass) {
        var dynamic = dynamicUniforms();
        var gl = (GlRenderPass) pass;
        // The linked shader may have optimized out entire blocks. Avoid writing unused UBOs.
        if (gl.usesBlock("Projection")) {
            try (MemoryStack stack = MemoryStack.stackPush()) {
                pass.setUniform("Projection", projection != null ? projection : dynamic.write(Std140Builder.onStack(stack, 64).putMat4f(RenderSystem.getProjectionMatrix()).get()));
            }
        }
        if (gl.usesBlock("Fog")) {
            try (MemoryStack stack = MemoryStack.stackPush()) {
                pass.setUniform("Fog", fog != null ? fog : dynamic.write(gameFog(stack)));
            }
        }
        if (gl.usesBlock("Globals")) {
            try (MemoryStack stack = MemoryStack.stackPush()) {
                pass.setUniform("Globals", dynamic.write(globals(stack)));
            }
        }
        if (gl.usesBlock("Lighting")) {
            try (MemoryStack stack = MemoryStack.stackPush()) {
                var lights = honeydusk.mixin.RenderSystemAccess.honeydusk$lights();
                pass.setUniform("Lighting", dynamic.write(Std140Builder.onStack(stack, 32).putVec3(lights[0]).putVec3(lights[1]).get()));
            }
        }
    }

    // 1.21.1 fades with distance once, straight from a start to an end, round the eye or round its column: put into the
    // block of the later fog so that the same fade comes out
    private static java.nio.ByteBuffer gameFog(MemoryStack stack) {
        if (gameFog != null) {
            var shade = gameFogColor;
            return Std140Builder.onStack(stack, 48).putVec4(shade.x(), shade.y(), shade.z(), shade.w()).putFloat(gameFog.environmentalStart)
                    .putFloat(gameFog.environmentalEnd).putFloat(gameFog.renderDistanceStart).putFloat(gameFog.renderDistanceEnd).putFloat(gameFog.skyEnd)
                    .putFloat(gameFog.cloudEnd).putFloat(0.0f).get();
        }
        float[] color = RenderSystem.getShaderFogColor();
        float start = RenderSystem.getShaderFogStart(), end = RenderSystem.getShaderFogEnd();
        boolean column = RenderSystem.getShaderFogShape() == FogShape.CYLINDER;
        float none = Float.MAX_VALUE;
        // the last value tells the shaders this is the game's own fog, which 1.21.1 eases into (see compat/include/fog.glsl)
        return Std140Builder.onStack(stack, 48).putVec4(color[0], color[1], color[2], color[3])
                .putFloat(column ? none : start).putFloat(column ? none : end)
                .putFloat(column ? start : none).putFloat(column ? end : none)
                .putFloat(end).putFloat(column ? honeydusk.compat.CloudRenderer.cloudRange() * 16.0f : end).putFloat(1.0f).get();
    }

    private static java.nio.ByteBuffer globals(MemoryStack stack) {
        var game = Minecraft.getInstance();
        var camera = game.gameRenderer.getMainCamera();
        var block = camera.getBlockPosition();
        var at = camera.getPosition();
        var window = game.getWindow();
        int extra = honeydusk.light.DynamicLights.EXTRA_BYTES + honeydusk.visuals.SunShadows.EXTRA_BYTES + honeydusk.visuals.Gusts.EXTRA_BYTES;
        // Terrain and visibility shaders add CameraOffset after subtracting CameraBlockPos.
        // The two terms together must subtract the exact camera position, including below zero.
        var values = Std140Builder.onStack(stack, 64 + extra).putIVec3(block.getX(), block.getY(), block.getZ())
                .putVec3((float) (block.getX() - at.x), (float) (block.getY() - at.y), (float) (block.getZ() - at.z))
                .putVec2(window.getWidth(), window.getHeight()).putFloat(RenderSystem.getShaderGlintAlpha()).putFloat(RenderSystem.getShaderGameTime())
                // 1.20.1's menus have no blur
                .putInt(0).putInt(0);
        // after the game's values, on a sixteen-byte step: the carried lights, the sun's shadows and the wind, where the land's shader reads them
        values.align(16);
        honeydusk.light.DynamicLights.write(values, at);
        honeydusk.visuals.SunShadows.write(values, at);
        honeydusk.visuals.Gusts.write(values, at);
        return values.get();
    }

    // the frames handed to the card, counted, and a fence after each of the last few: a buffer drawn in a frame may be
    // written again once the card is past that frame, with no fence of its own in the middle of a frame (which makes the
    // driver send off all the work so far)
    private static long frames;
    private static final java.util.ArrayDeque<Object[]> FRAME_FENCES = new java.util.ArrayDeque<>();

    public static long frameNumber() { return frames; }

    // waits until the card has done the frame of that number; the frame being drawn now cannot be waited for
    public static void awaitFrame(long frame) {
        while (!FRAME_FENCES.isEmpty() && (long) FRAME_FENCES.peekFirst()[0] <= frame) {
            var fence = (GpuFence) FRAME_FENCES.pollFirst()[1];
            while (!fence.awaitCompletion(1_000_000_000L)) Thread.onSpinWait();
        }
    }

    // at the end of every frame
    public static void frame() {
        FRAME_FENCES.addLast(new Object[] {frames, new GlFence()});
        // the card is never more than a few frames behind; older fences are let go without a wait
        while (FRAME_FENCES.size() > 8) ((GpuFence) FRAME_FENCES.pollFirst()[1]).close();
        frames++;
        if (dynamic != null) dynamic.frame();
        fog = projection = null;
        gameFog = null;
    }
}
