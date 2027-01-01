package honeydusk.compat;

import honeydusk.compat.ChunkSectionLayer;
import net.minecraft.client.renderer.chunk.SectionRenderDispatcher;

// a section's buffer for one layer knows its section and its layer
public interface SectionBufferOwner {
    SectionRenderDispatcher.RenderSection honeydusk$section();

    ChunkSectionLayer honeydusk$layer();

    void honeydusk$owner(SectionRenderDispatcher.RenderSection section, ChunkSectionLayer layer);
}
