package honeydusk.compat;

import net.minecraft.client.renderer.chunk.ChunkRenderDispatcher.CompiledChunk;

// A section handed a finished build. 1.21.1 hands it over through RenderSection.setCompiled, which may turn it down; 1.20.1
// writes it straight into the section, so it is asked right after, with the build it replaced to put back.
public interface CompiledKeep {
    // whether the build is kept over the one before
    boolean honeydusk$setting(CompiledChunk mesh, CompiledChunk before);

    void honeydusk$set(CompiledChunk mesh);
}
