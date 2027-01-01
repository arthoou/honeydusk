package honeydusk.gpu;

import com.mojang.blaze3d.platform.NativeImage;
import java.nio.ByteBuffer;
import java.util.OptionalDouble;
import java.util.OptionalInt;
import java.util.function.Supplier;

public interface CommandEncoder {
    RenderPass createRenderPass(Supplier<String> label, GpuTextureView color, OptionalInt clearColor);

    RenderPass createRenderPass(Supplier<String> label, GpuTextureView color, OptionalInt clearColor, GpuTextureView depth, OptionalDouble clearDepth);

    void clearColorTexture(GpuTexture texture, int argb);

    void clearColorAndDepthTextures(GpuTexture color, int argb, GpuTexture depth, double clearDepth);

    void clearDepthTexture(GpuTexture texture, double clearDepth);

    void writeToBuffer(GpuBufferSlice slice, ByteBuffer data);

    GpuBuffer.MappedView mapBuffer(GpuBuffer buffer, boolean read, boolean write);

    GpuBuffer.MappedView mapBuffer(GpuBufferSlice slice, boolean read, boolean write);

    void copyToBuffer(GpuBufferSlice from, GpuBufferSlice to);

    void writeToTexture(GpuTexture texture, NativeImage image);

    void writeToTexture(GpuTexture texture, NativeImage image, int mip, int layer, int x, int y, int width, int height, int fromX, int fromY);

    void writeToTexture(GpuTexture texture, ByteBuffer data, NativeImage.Format format, int mip, int layer, int x, int y, int width, int height);

    void copyTextureToTexture(GpuTexture from, GpuTexture to, int mip, int toX, int toY, int fromX, int fromY, int width, int height);

    GpuFence createFence();
}
