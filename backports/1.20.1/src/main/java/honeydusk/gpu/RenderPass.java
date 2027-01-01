package honeydusk.gpu;

import com.mojang.blaze3d.vertex.VertexFormat;
import java.util.Collection;
import java.util.function.BiConsumer;
import java.util.function.Supplier;

public interface RenderPass extends AutoCloseable {
    void pushDebugGroup(Supplier<String> label);

    void popDebugGroup();

    void setPipeline(RenderPipeline pipeline);

    void bindTexture(String name, GpuTextureView view, GpuSampler sampler);

    void setUniform(String name, GpuBuffer buffer);

    void setUniform(String name, GpuBufferSlice slice);

    void enableScissor(int x, int y, int width, int height);

    void disableScissor();

    void setVertexBuffer(int slot, GpuBuffer buffer);

    void setIndexBuffer(GpuBuffer buffer, VertexFormat.IndexType type);

    void drawIndexed(int baseVertex, int firstIndex, int indexCount, int instances);

    <T> void drawMultipleIndexed(Collection<Draw<T>> draws, GpuBuffer sharedIndex, VertexFormat.IndexType sharedType, Collection<String> uniforms, T argument);

    void draw(int firstVertex, int vertexCount);

    @Override void close();

    record Draw<T>(int slot, GpuBuffer vertexBuffer, GpuBuffer indexBuffer, VertexFormat.IndexType indexType, int firstIndex, int indexCount,
                   BiConsumer<T, UniformUploader> uniformUploaderConsumer) {
        public Draw(int slot, GpuBuffer vertexBuffer, GpuBuffer indexBuffer, VertexFormat.IndexType indexType, int firstIndex, int indexCount) {
            this(slot, vertexBuffer, indexBuffer, indexType, firstIndex, indexCount, null);
        }
    }

    interface UniformUploader {
        void upload(String name, GpuBufferSlice slice);
    }
}
