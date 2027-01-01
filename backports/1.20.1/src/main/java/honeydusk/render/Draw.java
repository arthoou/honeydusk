package honeydusk.render;

import honeydusk.gpu.GpuBuffer;
import honeydusk.gpu.GpuBufferSlice;
import honeydusk.gpu.BlendFunction;
import honeydusk.gpu.DestFactor;
import honeydusk.gpu.SourceFactor;
import honeydusk.gpu.RenderPipeline;
import honeydusk.gpu.DepthTestFunction;
import honeydusk.gpu.UniformType;
import honeydusk.gpu.RenderPass;
import com.mojang.blaze3d.systems.RenderSystem;
import honeydusk.gpu.FilterMode;
import honeydusk.gpu.GpuTextureView;
import com.mojang.blaze3d.vertex.BufferBuilder;
import honeydusk.compat.ByteBufferBuilder;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.resources.ResourceLocation;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector4f;

public final class Draw {
    private Draw() {}

    // every pipeline made here, in the order it was made
    private static final java.util.List<RenderPipeline> MADE = new java.util.concurrent.CopyOnWriteArrayList<>();

    public static java.util.List<RenderPipeline> made() { return MADE; }

    public static RenderPipeline pipeline(String location, String vertexShader, ResourceLocation fragmentShader, VertexFormat format, boolean quads,
                                          BlendFunction blend, boolean overWorld, boolean fog, boolean textured) {
        return pipeline(location, vertexShader, fragmentShader, format, quads, blend, overWorld, false, fog, textured);
    }

    // for solid things in the world, which hide what is behind them
    public static RenderPipeline solid(String location, String vertexShader, ResourceLocation fragmentShader, VertexFormat format) {
        return pipeline(location, vertexShader, fragmentShader, format, true, BlendFunction.TRANSLUCENT, true, true, true, true);
    }

    private static RenderPipeline pipeline(String location, String vertexShader, ResourceLocation fragmentShader, VertexFormat format, boolean quads,
                                           BlendFunction blend, boolean overWorld, boolean hides, boolean fog, boolean textured) {
        var builder = RenderPipeline.builder()
                .withUniform("DynamicTransforms", UniformType.UNIFORM_BUFFER)
                .withUniform("Projection", UniformType.UNIFORM_BUFFER);
        if (fog) builder.withUniform("Fog", UniformType.UNIFORM_BUFFER);
        if (textured) builder.withSampler("Sampler0").withSampler("Sampler2");
        builder.withLocation(location).withVertexShader(new ResourceLocation(vertexShader)).withFragmentShader(fragmentShader)
                .withCull(false)
                .withVertexFormat(format, quads ? VertexFormat.Mode.QUADS : VertexFormat.Mode.TRIANGLES);
        if (blend == null) builder.withoutBlend();
        else builder.withBlend(blend);
        if (overWorld) builder.withDepthTestFunction(DepthTestFunction.LEQUAL_DEPTH_TEST).withDepthWrite(hides);
        else builder.withDepthTestFunction(DepthTestFunction.NO_DEPTH_TEST).withDepthWrite(false);
        var made = builder.build();
        MADE.add(made);
        return made;
    }

    public static String device() {
        return honeydusk.gpu.Gpu.device().getRenderer().toLowerCase(java.util.Locale.ROOT);
    }

    public static BlendFunction multiplying() {
        return new BlendFunction(SourceFactor.DST_COLOR, DestFactor.SRC_COLOR);
    }

    public static honeydusk.compat.Builder builder(honeydusk.compat.ByteBufferBuilder bytes, VertexFormat format, boolean quads) {
        return new honeydusk.compat.Builder(bytes, quads ? VertexFormat.Mode.QUADS : VertexFormat.Mode.TRIANGLES, format);
    }

    public static GpuBufferSlice transform(Matrix4f modelView, float red, float green, float blue, float alpha) {
        return honeydusk.gpu.Gpu.dynamicUniforms().writeTransform(modelView, new Vector4f(red, green, blue, alpha), new Vector3f(), new Matrix4f());
    }

    // a draw with values of its own in the block's offset and texture matrix
    public static GpuBufferSlice transform(Matrix4f modelView, Vector4f color, Vector3f offset, Matrix4f values) {
        return honeydusk.gpu.Gpu.dynamicUniforms().writeTransform(modelView, color, offset, values);
    }

    public static void begin(RenderPass pass, RenderPipeline pipeline, GpuBufferSlice transform) {
        pass.setPipeline(pipeline);
        honeydusk.gpu.Gpu.bindDefaultUniforms(pass);
        pass.setUniform("DynamicTransforms", transform);
    }

    public static void texture(RenderPass pass, String name, GpuTextureView view, boolean smooth) {
        pass.bindTexture(name, view, honeydusk.gpu.Gpu.samplers().getClampToEdge(smooth ? FilterMode.LINEAR : FilterMode.NEAREST));
    }

    // a picture that repeats past its edges
    public static void tile(RenderPass pass, String name, GpuTextureView view) {
        pass.bindTexture(name, view, honeydusk.gpu.Gpu.samplers().getRepeat(FilterMode.LINEAR));
    }

    public static GpuBuffer buffer(String name, int usage, int size) {
        return honeydusk.gpu.Gpu.device().createBuffer(() -> name, usage, (long) size);
    }

    public static void triangles(RenderPass pass, GpuBuffer vertices, int vertexSize, int first, int count) {
        pass.setVertexBuffer(0, vertices);
        pass.draw(first, count);
    }

    public static void quads(RenderPass pass, GpuBuffer vertices, int vertexSize, int quads) { quads(pass, vertices, vertexSize, 0, quads); }

    public static void quads(RenderPass pass, GpuBuffer vertices, int vertexSize, int first, int quads) {
        var indices = honeydusk.gpu.Gpu.sequential(VertexFormat.Mode.QUADS);
        int indexCount = quads * 6;
        pass.setVertexBuffer(0, vertices);
        pass.setIndexBuffer(indices.getBuffer((first + quads) * 6), indices.type());
        pass.drawIndexed(0, first * 6, indexCount, 1);
    }

    public static void mesh(RenderPass pass, GpuBuffer vertices, GpuBuffer indices, int first, int count) {
        pass.setIndexBuffer(indices, VertexFormat.IndexType.SHORT);
        pass.setVertexBuffer(0, vertices);
        indexed(pass, first, count);
    }

    public static void indexed(RenderPass pass, int first, int count) {
        pass.drawIndexed(0, first, count, 1);
    }
}
