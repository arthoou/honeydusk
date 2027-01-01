package honeydusk.gpu;

import java.nio.ByteBuffer;
import java.util.OptionalDouble;
import java.util.function.Supplier;

public interface GpuDevice {
    CommandEncoder createCommandEncoder();

    GpuSampler createSampler(AddressMode u, AddressMode v, FilterMode minify, FilterMode magnify, int anisotropy, OptionalDouble maxLod);

    GpuTexture createTexture(Supplier<String> label, int usage, TextureFormat format, int width, int height, int layers, int mips);

    GpuTexture createTexture(String label, int usage, TextureFormat format, int width, int height, int layers, int mips);

    GpuTextureView createTextureView(GpuTexture texture);

    GpuTextureView createTextureView(GpuTexture texture, int baseMip, int mips);

    GpuBuffer createBuffer(Supplier<String> label, int usage, long size);

    GpuBuffer createBuffer(Supplier<String> label, int usage, ByteBuffer data);

    String getVendor();

    String getRenderer();

    String getVersion();

    String getBackendName();

    String getImplementationInformation();

    int getMaxTextureSize();

    int getUniformOffsetAlignment();

    void precompilePipeline(RenderPipeline pipeline);

    void clearPipelineCache();
}
