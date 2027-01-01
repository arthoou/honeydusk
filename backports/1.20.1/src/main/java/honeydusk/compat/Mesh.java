package honeydusk.compat;

import com.mojang.blaze3d.vertex.BufferBuilder;
import java.nio.ByteBuffer;

// what a build gives back, as 1.21's MeshData: the vertices and indices made, freed with close()
public final class Mesh implements AutoCloseable {
    public final BufferBuilder.RenderedBuffer rendered;

    Mesh(BufferBuilder.RenderedBuffer rendered) { this.rendered = rendered; }

    public ByteBuffer vertexBuffer() { return rendered.vertexBuffer(); }

    // 1.21 gives no index buffer where the indices run in order; 1.20.1 gives an empty slice there
    public ByteBuffer indexBuffer() { return rendered.drawState().sequentialIndex() ? null : rendered.indexBuffer(); }

    public BufferBuilder.DrawState drawState() { return rendered.drawState(); }

    // as 1.21's BufferUploader.drawWithShader(MeshData)
    public void draw() { com.mojang.blaze3d.vertex.BufferUploader.drawWithShader(rendered); }

    @Override public void close() { rendered.release(); }
}
