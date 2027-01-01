package honeydusk.mixin;

import honeydusk.compat.SectionBufferOwner;

import com.mojang.blaze3d.vertex.VertexBuffer;
import honeydusk.compat.ChunkSectionLayer;
import net.minecraft.client.renderer.chunk.ChunkRenderDispatcher;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin(VertexBuffer.class)
abstract class SectionBufferMixin implements SectionBufferOwner {
    @Unique private ChunkRenderDispatcher.RenderChunk honeydusk$section;
    @Unique private ChunkSectionLayer honeydusk$layer;

    @Override public ChunkRenderDispatcher.RenderChunk honeydusk$section() { return honeydusk$section; }

    @Override public ChunkSectionLayer honeydusk$layer() { return honeydusk$layer; }

    @Override
    public void honeydusk$owner(ChunkRenderDispatcher.RenderChunk section, ChunkSectionLayer layer) {
        honeydusk$section = section;
        honeydusk$layer = layer;
    }
}
