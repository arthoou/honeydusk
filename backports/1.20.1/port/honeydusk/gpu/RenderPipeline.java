package honeydusk.gpu;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.minecraft.resources.ResourceLocation;

// everything fixed about a kind of draw: its shaders, what they read, and the state the card is put in for it
public class RenderPipeline {
    private final ResourceLocation location, vertexShader, fragmentShader;
    private final ShaderDefines defines;
    private final List<String> samplers;
    private final List<UniformDescription> uniforms;
    private final Optional<BlendFunction> blend;
    private final DepthTestFunction depthTest;
    private final PolygonMode polygonMode;
    private final boolean cull, writeColor, writeAlpha, writeDepth;
    private final LogicOp colorLogic;
    private final VertexFormat vertexFormat;
    private final VertexFormat.Mode mode;
    private final float depthBiasScale, depthBiasConstant;
    // the program made from it, once it is first drawn with
    GlProgram program;
    boolean failed;

    protected RenderPipeline(ResourceLocation location, ResourceLocation vertexShader, ResourceLocation fragmentShader, ShaderDefines defines, List<String> samplers,
                             List<UniformDescription> uniforms, Optional<BlendFunction> blend, DepthTestFunction depthTest, PolygonMode polygonMode, boolean cull,
                             boolean writeColor, boolean writeAlpha, boolean writeDepth, LogicOp colorLogic, VertexFormat vertexFormat, VertexFormat.Mode mode,
                             float depthBiasScale, float depthBiasConstant) {
        this.location = location;
        this.vertexShader = vertexShader;
        this.fragmentShader = fragmentShader;
        this.defines = defines;
        this.samplers = samplers;
        this.uniforms = uniforms;
        this.blend = blend;
        this.depthTest = depthTest;
        this.polygonMode = polygonMode;
        this.cull = cull;
        this.writeColor = writeColor;
        this.writeAlpha = writeAlpha;
        this.writeDepth = writeDepth;
        this.colorLogic = colorLogic;
        this.vertexFormat = vertexFormat;
        this.mode = mode;
        this.depthBiasScale = depthBiasScale;
        this.depthBiasConstant = depthBiasConstant;
        Gpu.made(this);
    }

    public record UniformDescription(String name, UniformType type, TextureFormat textureFormat) {
        public UniformDescription(String name, UniformType type) { this(name, type, null); }
    }

    @Override public String toString() { return location.toString(); }

    public DepthTestFunction getDepthTestFunction() { return depthTest; }

    public PolygonMode getPolygonMode() { return polygonMode; }

    public boolean isCull() { return cull; }

    public LogicOp getColorLogic() { return colorLogic; }

    public Optional<BlendFunction> getBlendFunction() { return blend; }

    public boolean isWriteColor() { return writeColor; }

    public boolean isWriteAlpha() { return writeAlpha; }

    public boolean isWriteDepth() { return writeDepth; }

    public float getDepthBiasScaleFactor() { return depthBiasScale; }

    public float getDepthBiasConstant() { return depthBiasConstant; }

    public ResourceLocation getLocation() { return location; }

    public VertexFormat getVertexFormat() { return vertexFormat; }

    public VertexFormat.Mode getVertexFormatMode() { return mode; }

    public ResourceLocation getVertexShader() { return vertexShader; }

    public ResourceLocation getFragmentShader() { return fragmentShader; }

    public ShaderDefines getShaderDefines() { return defines; }

    public List<String> getSamplers() { return samplers; }

    public List<UniformDescription> getUniforms() { return uniforms; }

    public boolean wantsDepthTexture() { return depthTest != DepthTestFunction.NO_DEPTH_TEST || writeDepth; }

    public static Builder builder(Snippet... snippets) {
        var builder = new Builder();
        for (var snippet : snippets) builder.withSnippet(snippet);
        return builder;
    }

    public record Snippet(Optional<ResourceLocation> vertexShader, Optional<ResourceLocation> fragmentShader, Optional<ShaderDefines> defines,
                          Optional<List<String>> samplers, Optional<List<UniformDescription>> uniforms, Optional<Optional<BlendFunction>> blend,
                          Optional<DepthTestFunction> depthTest, Optional<PolygonMode> polygonMode, Optional<Boolean> cull, Optional<Boolean> writeColor,
                          Optional<Boolean> writeAlpha, Optional<Boolean> writeDepth, Optional<LogicOp> colorLogic, Optional<VertexFormat> vertexFormat,
                          Optional<VertexFormat.Mode> mode) {}

    public static class Builder {
        private Optional<ResourceLocation> location = Optional.empty(), vertexShader = Optional.empty(), fragmentShader = Optional.empty();
        private Optional<ShaderDefines.Builder> defines = Optional.empty();
        private Optional<List<String>> samplers = Optional.empty();
        private Optional<List<UniformDescription>> uniforms = Optional.empty();
        private Optional<Optional<BlendFunction>> blend = Optional.empty();
        private Optional<DepthTestFunction> depthTest = Optional.empty();
        private Optional<PolygonMode> polygonMode = Optional.empty();
        private Optional<Boolean> cull = Optional.empty(), writeColor = Optional.empty(), writeAlpha = Optional.empty(), writeDepth = Optional.empty();
        private Optional<LogicOp> colorLogic = Optional.empty();
        private Optional<VertexFormat> vertexFormat = Optional.empty();
        private Optional<VertexFormat.Mode> mode = Optional.empty();
        private float depthBiasScale, depthBiasConstant;

        Builder() {}

        public Builder withLocation(String location) { return withLocation(ResourceLocation.withDefaultNamespace(location)); }

        public Builder withLocation(ResourceLocation location) { this.location = Optional.of(location); return this; }

        public Builder withFragmentShader(String shader) {
            // every pipeline that draws the land has a place for the map of the sun's shadows
            if (shader.equals("core/terrain")) honeydusk.render.SunCast.seat(this);
            return withFragmentShader(ResourceLocation.withDefaultNamespace(shader));
        }

        public Builder withFragmentShader(ResourceLocation shader) { fragmentShader = Optional.of(shader); return this; }

        public Builder withVertexShader(String shader) { return withVertexShader(ResourceLocation.withDefaultNamespace(shader)); }

        public Builder withVertexShader(ResourceLocation shader) { vertexShader = Optional.of(shader); return this; }

        private ShaderDefines.Builder defines() {
            if (defines.isEmpty()) defines = Optional.of(ShaderDefines.builder());
            return defines.get();
        }

        public Builder withShaderDefine(String flag) { defines().define(flag); return this; }

        public Builder withShaderDefine(String name, int value) { defines().define(name, value); return this; }

        public Builder withShaderDefine(String name, float value) { defines().define(name, value); return this; }

        public Builder withSampler(String sampler) {
            if (samplers.isEmpty()) samplers = Optional.of(new ArrayList<>());
            samplers.get().add(sampler);
            return this;
        }

        public Builder withUniform(String name, UniformType type) { return withUniform(name, type, null); }

        public Builder withUniform(String name, UniformType type, TextureFormat format) {
            if (uniforms.isEmpty()) uniforms = Optional.of(new ArrayList<>());
            uniforms.get().add(new UniformDescription(name, type, format));
            return this;
        }

        public Builder withDepthTestFunction(DepthTestFunction function) { depthTest = Optional.of(function); return this; }

        public Builder withPolygonMode(PolygonMode polygon) { polygonMode = Optional.of(polygon); return this; }

        public Builder withCull(boolean on) { cull = Optional.of(on); return this; }

        public Builder withBlend(BlendFunction function) { blend = Optional.of(Optional.of(function)); return this; }

        public Builder withoutBlend() { blend = Optional.of(Optional.empty()); return this; }

        public Builder withColorWrite(boolean color) { writeColor = Optional.of(color); writeAlpha = Optional.of(color); return this; }

        public Builder withColorWrite(boolean color, boolean alpha) { writeColor = Optional.of(color); writeAlpha = Optional.of(alpha); return this; }

        public Builder withDepthWrite(boolean depth) { writeDepth = Optional.of(depth); return this; }

        public Builder withColorLogic(LogicOp logic) { colorLogic = Optional.of(logic); return this; }

        public Builder withVertexFormat(VertexFormat format, VertexFormat.Mode drawMode) {
            vertexFormat = Optional.of(format);
            mode = Optional.of(drawMode);
            return this;
        }

        public Builder withDepthBias(float scale, float constant) {
            depthBiasScale = scale;
            depthBiasConstant = constant;
            return this;
        }

        void withSnippet(Snippet snippet) {
            snippet.vertexShader().ifPresent(shader -> vertexShader = Optional.of(shader));
            snippet.fragmentShader().ifPresent(shader -> fragmentShader = Optional.of(shader));
            snippet.defines().ifPresent(more -> {
                more.flags().forEach(this::withShaderDefine);
                more.values().forEach((name, value) -> defines().values.put(name, value));
            });
            snippet.samplers().ifPresent(list -> list.forEach(this::withSampler));
            snippet.uniforms().ifPresent(list -> list.forEach(uniform -> withUniform(uniform.name(), uniform.type(), uniform.textureFormat())));
            snippet.blend().ifPresent(function -> blend = Optional.of(function));
            snippet.depthTest().ifPresent(function -> depthTest = Optional.of(function));
            snippet.polygonMode().ifPresent(polygon -> polygonMode = Optional.of(polygon));
            snippet.cull().ifPresent(on -> cull = Optional.of(on));
            snippet.writeColor().ifPresent(on -> writeColor = Optional.of(on));
            snippet.writeAlpha().ifPresent(on -> writeAlpha = Optional.of(on));
            snippet.writeDepth().ifPresent(on -> writeDepth = Optional.of(on));
            snippet.colorLogic().ifPresent(logic -> colorLogic = Optional.of(logic));
            snippet.vertexFormat().ifPresent(format -> vertexFormat = Optional.of(format));
            snippet.mode().ifPresent(drawMode -> mode = Optional.of(drawMode));
        }

        public Snippet buildSnippet() {
            return new Snippet(vertexShader, fragmentShader, defines.map(ShaderDefines.Builder::build), samplers.map(List::copyOf), uniforms.map(List::copyOf), blend,
                    depthTest, polygonMode, cull, writeColor, writeAlpha, writeDepth, colorLogic, vertexFormat, mode);
        }

        public RenderPipeline build() {
            return new RenderPipeline(location.orElseThrow(() -> new IllegalStateException("a pipeline needs a location")),
                    vertexShader.orElseThrow(() -> new IllegalStateException("a pipeline needs a vertex shader")),
                    fragmentShader.orElseThrow(() -> new IllegalStateException("a pipeline needs a fragment shader")),
                    defines.map(ShaderDefines.Builder::build).orElse(ShaderDefines.EMPTY), samplers.map(List::copyOf).orElse(List.of()),
                    uniforms.map(List::copyOf).orElse(List.of()), blend.orElse(Optional.empty()), depthTest.orElse(DepthTestFunction.LEQUAL_DEPTH_TEST),
                    polygonMode.orElse(PolygonMode.FILL), cull.orElse(true), writeColor.orElse(true), writeAlpha.orElse(true), writeDepth.orElse(true),
                    colorLogic.orElse(LogicOp.NONE), vertexFormat.orElse(DefaultVertexFormat.POSITION), mode.orElse(VertexFormat.Mode.QUADS),
                    depthBiasScale, depthBiasConstant);
        }
    }
}
