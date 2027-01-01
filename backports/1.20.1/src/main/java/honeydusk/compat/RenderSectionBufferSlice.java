package honeydusk.compat;

import honeydusk.gpu.GpuBuffer;

// where a layer of a section lies in the shared buffers
public record RenderSectionBufferSlice(GpuBuffer vertexBuffer, long vertexBufferOffset, GpuBuffer indexBuffer, long indexBufferOffset) {}
