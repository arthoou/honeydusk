package honeydusk.mixin;

import honeydusk.compat.SectionBufferOwner;

import com.mojang.blaze3d.vertex.VertexBuffer;
import honeydusk.compat.ChunkSectionLayer;
import net.minecraft.client.renderer.chunk.SectionRenderDispatcher;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin(VertexBuffer.class)
abstract class SectionBufferMixin implements SectionBufferOwner {
    @Unique private SectionRenderDispatcher.RenderSection honeydusk$section;
    @Unique private ChunkSectionLayer honeydusk$layer;

    @Override public SectionRenderDispatcher.RenderSection honeydusk$section() { return honeydusk$section; }

    @Override public ChunkSectionLayer honeydusk$layer() { return honeydusk$layer; }

    @Override
    public void honeydusk$owner(SectionRenderDispatcher.RenderSection section, ChunkSectionLayer layer) {
        honeydusk$section = section;
        honeydusk$layer = layer;
    }
}
