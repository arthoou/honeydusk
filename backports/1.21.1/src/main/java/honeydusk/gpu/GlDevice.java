package honeydusk.gpu;

import java.nio.ByteBuffer;
import java.util.OptionalDouble;
import java.util.function.Supplier;
import org.lwjgl.opengl.GL11;

final class GlDevice implements GpuDevice {
    private final GlCommandEncoder encoder = new GlCommandEncoder();

    @Override public CommandEncoder createCommandEncoder() { return encoder; }

    @Override
    public GpuSampler createSampler(AddressMode u, AddressMode v, FilterMode minify, FilterMode magnify, int anisotropy, OptionalDouble maxLod) {
        return new GpuSampler(u, v, minify, magnify, anisotropy, maxLod);
    }

    @Override
    public GpuTexture createTexture(Supplier<String> label, int usage, TextureFormat format, int width, int height, int layers, int mips) {
        return createTexture(label == null ? "Honeydusk texture" : label.get(), usage, format, width, height, layers, mips);
    }

    @Override
    public GpuTexture createTexture(String label, int usage, TextureFormat format, int width, int height, int layers, int mips) {
        if (layers != 1) throw new UnsupportedOperationException("only flat textures in honeydusk.gpu (" + label + ")");
        return new GlTexture(usage, label, format, width, height, layers, Math.max(1, mips));
    }

    @Override public GpuTextureView createTextureView(GpuTexture texture) { return createTextureView(texture, 0, texture.getMipLevels()); }

    @Override public GpuTextureView createTextureView(GpuTexture texture, int baseMip, int mips) { return new GlTextureView((GlTexture) texture, baseMip, mips); }

    @Override public GpuBuffer createBuffer(Supplier<String> label, int usage, long size) { return new GlBuffer(label == null ? () -> "Honeydusk buffer" : label, usage, size, null); }

    @Override
    public GpuBuffer createBuffer(Supplier<String> label, int usage, ByteBuffer data) {
        return new GlBuffer(label == null ? () -> "Honeydusk buffer" : label, usage, data.remaining(), data);
    }

    @Override public String getVendor() { return GL11.glGetString(GL11.GL_VENDOR); }

    @Override public String getRenderer() { return GL11.glGetString(GL11.GL_RENDERER); }

    @Override public String getVersion() { return GL11.glGetString(GL11.GL_VERSION); }

    @Override public String getBackendName() { return "OpenGL"; }

    @Override public String getImplementationInformation() { return getRenderer() + " GL version " + getVersion() + ", " + getVendor(); }

    @Override public int getMaxTextureSize() { return GL11.glGetInteger(GL11.GL_MAX_TEXTURE_SIZE); }

    @Override public int getUniformOffsetAlignment() { return Gpu.uniformAlignment(); }

    @Override public void precompilePipeline(RenderPipeline pipeline) { GlProgram.of(pipeline); }

    @Override public void clearPipelineCache() { Gpu.clearPrograms(); }
}
