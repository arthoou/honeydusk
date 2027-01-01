package honeydusk.compat;

import honeydusk.compat.ChunkSectionLayer;
import net.minecraft.client.renderer.chunk.ChunkRenderDispatcher;

// a section's buffer for one layer knows its section and its layer
public interface SectionBufferOwner {
    ChunkRenderDispatcher.RenderChunk honeydusk$section();

    ChunkSectionLayer honeydusk$layer();

    void honeydusk$owner(ChunkRenderDispatcher.RenderChunk section, ChunkSectionLayer layer);
}
