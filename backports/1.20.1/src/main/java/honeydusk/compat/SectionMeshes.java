package honeydusk.compat;

import net.minecraft.client.renderer.chunk.ChunkRenderDispatcher;

public interface SectionMeshes {
    // a mesh that has something in the shared buffers and is not on screen yet
    void honeydusk$pending(ChunkRenderDispatcher.CompiledChunk mesh);
}
