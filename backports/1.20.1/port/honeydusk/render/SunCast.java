package honeydusk.render;

import honeydusk.gpu.GpuBuffer;
import honeydusk.gpu.GpuBufferSlice;
import honeydusk.gpu.RenderPipeline;
import honeydusk.gpu.UniformType;
import honeydusk.gpu.RenderPass;
import com.mojang.blaze3d.systems.RenderSystem;
import honeydusk.gpu.GpuTextureView;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import java.nio.ByteBuffer;
import java.util.Optional;
import java.util.OptionalDouble;
import java.util.OptionalInt;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import honeydusk.compat.ChunkSectionLayer;
import net.minecraft.client.renderer.chunk.SectionRenderDispatcher;
import org.joml.Matrix4f;

// draws the land as the light sees it into a map of depths, with the game's own buffers and the land's own shader
public final class SunCast {
    private static RenderPipeline solid, cutout, body;
    private static GpuBufferSlice plain;

    private SunCast() {}

    // gives a pipeline of the land a place for the map
    public static void seat(RenderPipeline.Builder builder) { builder.withSampler(SunMap.SAMPLER).withSampler(SunMap.BODY_SAMPLER); }

    public static void draw(LevelRenderer renderer, SectionRenderDispatcher dispatcher, int slot, int size, Matrix4f light, boolean first) {
        if (dispatcher == null) return;
        if (solid == null) {
            solid = build(false);
            cutout = build(true);
        }
        var target = SunMap.target(slot, size);
        var projection = plain();
        var land = DrawGroups.casters(dispatcher, light, Minecraft.getInstance().getTextureManager());
        try (var pass = open(target, size, first)) {
            honeydusk.gpu.Gpu.bindDefaultUniforms(pass);
            pass.setUniform("Projection", projection);
            DrawGroups.draw(land, pass, ChunkSectionLayer.SOLID, solid);
            DrawGroups.draw(land, pass, ChunkSectionLayer.CUTOUT, cutout);
        }
    }


    private static RenderPipeline build(boolean cutout) {
        var builder = RenderPipeline.builder()
                .withUniform("Globals", UniformType.UNIFORM_BUFFER).withUniform("Fog", UniformType.UNIFORM_BUFFER)
                .withUniform("Projection", UniformType.UNIFORM_BUFFER).withUniform("ChunkSection", UniformType.UNIFORM_BUFFER)
                .withSampler("Sampler0").withSampler("Sampler2").withVertexFormat(DefaultVertexFormat.BLOCK, VertexFormat.Mode.QUADS)
                .withDepthTestFunction(honeydusk.gpu.DepthTestFunction.GREATER_DEPTH_TEST).withDepthWrite(true).withCull(false)
                .withoutBlend().withColorWrite(false, false)
                .withVertexShader("core/terrain").withFragmentShader("core/terrain").withShaderDefine("HONEYDUSK_SUN_MAP")
                .withLocation("pipeline/honeydusk_sun_map" + (cutout ? "_cutout" : ""));
        if (cutout) builder.withShaderDefine("ALPHA_CUTOUT", 0.5f);
        return builder.build();
    }

    // draws what moves, given as the corners of its sides, into its own map
    public static void bodies(Matrix4f light, ByteBuffer corners, int size) {
        if (body == null) body = bodyPipeline();
        int side = 4 * DefaultVertexFormat.POSITION.getVertexSize(), quads = corners == null ? 0 : corners.remaining() / side;
        var buffer = quads == 0 ? null : SunMap.corners(corners);
        var transform = Draw.transform(light, 1.0f, 1.0f, 1.0f, 1.0f);
        var projection = plain();
        try (var pass = open(SunMap.target(SunMap.BODIES, size), size, true)) {
            if (quads == 0) return;
            Draw.begin(pass, body, transform);
            pass.setUniform("Projection", projection);
            Draw.quads(pass, buffer, side / 4, quads);
        }
    }

    private static GpuBufferSlice plain() {
        if (plain == null) {
            // a projection that leaves what it is given as it is, kept for good
            var data = org.lwjgl.system.MemoryUtil.memAlloc(64);
            new Matrix4f().get(data);
            plain = honeydusk.gpu.Gpu.device().createBuffer(() -> "Honeydusk sun map", GpuBuffer.USAGE_UNIFORM, data).slice();
            org.lwjgl.system.MemoryUtil.memFree(data);
        }
        return plain;
    }

    private static RenderPass open(GpuTextureView target, int size, boolean clear) {
        return honeydusk.gpu.Gpu.device().createCommandEncoder().createRenderPass(() -> "Honeydusk sun map", SunColour.of(size), OptionalInt.empty(), target,
                clear ? OptionalDouble.of(0.0) : OptionalDouble.empty());
    }

    private static RenderPipeline bodyPipeline() {
        return RenderPipeline.builder().withUniform("Globals", UniformType.UNIFORM_BUFFER).withUniform("Fog", UniformType.UNIFORM_BUFFER)
                .withUniform("Projection", UniformType.UNIFORM_BUFFER).withUniform("DynamicTransforms", UniformType.UNIFORM_BUFFER)
                .withVertexFormat(DefaultVertexFormat.POSITION, VertexFormat.Mode.QUADS)
                .withDepthTestFunction(honeydusk.gpu.DepthTestFunction.GREATER_DEPTH_TEST).withDepthWrite(true).withCull(false)
                .withoutBlend().withColorWrite(false, false)
                .withVertexShader("core/position").withFragmentShader("core/position").withLocation("pipeline/honeydusk_body_map").build();
    }
}
