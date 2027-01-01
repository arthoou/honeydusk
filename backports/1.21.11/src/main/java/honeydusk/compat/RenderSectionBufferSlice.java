package honeydusk.compat;

import com.mojang.blaze3d.buffers.GpuBuffer;

// where a layer of a section lies in the shared buffers
public record RenderSectionBufferSlice(GpuBuffer vertexBuffer, long vertexBufferOffset, GpuBuffer indexBuffer, long indexBufferOffset) {}
