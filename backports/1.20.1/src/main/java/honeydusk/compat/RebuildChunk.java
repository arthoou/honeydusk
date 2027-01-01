package honeydusk.compat;

import net.minecraft.client.renderer.chunk.ChunkRenderDispatcher;
import net.minecraft.client.renderer.chunk.RenderChunkRegion;
import net.minecraft.core.SectionPos;

// 1.20.1 builds a section inside its RebuildTask, which reaches the section only through its outer instance. The task keeps
// the section and the region it reads here, so the hooks on the build know what they are building.
public interface RebuildChunk {
    ChunkRenderDispatcher.RenderChunk honeydusk$chunk();

    RenderChunkRegion honeydusk$region();

    default SectionPos honeydusk$section() { return SectionPos.of(honeydusk$chunk().getOrigin()); }
}
