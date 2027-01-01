package honeydusk.compat;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import honeydusk.gpu.BlendFunction;
import honeydusk.gpu.RenderPipeline;
import honeydusk.gpu.UniformType;
import net.minecraft.client.renderer.RenderType;

// The layers of the land as 1.21.5 and later name them, over the chunk render types of 1.21.1 (the same five, in the
// same order). Each has the pipeline Honeydusk draws it with through honeydusk.gpu.
public enum ChunkSectionLayer {
    SOLID("solid", false, 0.0f, false),
    CUTOUT_MIPPED("cutout_mipped", false, 0.5f, false),
    CUTOUT("cutout", false, 0.1f, false),
    TRANSLUCENT("translucent", true, 0.0f, true),
    TRIPWIRE("tripwire", true, 0.1f, true);

    private final String label;
    private final boolean sorted;
    private final RenderPipeline pipeline;

    ChunkSectionLayer(String label, boolean sorted, float cutout, boolean blended) {
        this.label = label;
        this.sorted = sorted;
        var builder = RenderPipeline.builder().withLocation("pipeline/" + label).withVertexShader("core/terrain").withFragmentShader("core/terrain")
                .withSampler("Sampler0").withSampler("Sampler2").withUniform("Projection", UniformType.UNIFORM_BUFFER).withUniform("Fog", UniformType.UNIFORM_BUFFER)
                .withUniform("Globals", UniformType.UNIFORM_BUFFER).withUniform("ChunkSection", UniformType.UNIFORM_BUFFER)
                .withVertexFormat(DefaultVertexFormat.BLOCK, VertexFormat.Mode.QUADS);
        if (cutout > 0.0f) builder.withShaderDefine("ALPHA_CUTOUT", cutout);
        if (blended) builder.withBlend(BlendFunction.TRANSLUCENT);
        pipeline = builder.build();
    }

    public String label() { return label; }

    // whether its faces are put in order from the eye when uploaded
    public boolean sortOnUpload() { return sorted; }

    public RenderPipeline pipeline() { return pipeline; }

    public VertexFormat vertexFormat() { return DefaultVertexFormat.BLOCK; }

    public RenderType renderType() {
        return switch (this) {
            case SOLID -> RenderType.solid();
            case CUTOUT_MIPPED -> RenderType.cutoutMipped();
            case CUTOUT -> RenderType.cutout();
            case TRANSLUCENT -> RenderType.translucent();
            case TRIPWIRE -> RenderType.tripwire();
        };
    }

    public static ChunkSectionLayer of(RenderType type) {
        if (type == RenderType.solid()) return SOLID;
        if (type == RenderType.cutoutMipped()) return CUTOUT_MIPPED;
        if (type == RenderType.cutout()) return CUTOUT;
        if (type == RenderType.translucent()) return TRANSLUCENT;
        if (type == RenderType.tripwire()) return TRIPWIRE;
        return null;
    }
}
