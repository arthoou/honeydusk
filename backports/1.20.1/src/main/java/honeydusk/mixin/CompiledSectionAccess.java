package honeydusk.mixin;

import com.mojang.blaze3d.vertex.BufferBuilder;
import net.minecraft.client.renderer.chunk.ChunkRenderDispatcher;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(ChunkRenderDispatcher.CompiledChunk.class)
public interface CompiledSectionAccess {
    @Accessor("transparencyState") BufferBuilder.SortState honeydusk$sortState();

    @Accessor("transparencyState") void honeydusk$sortState(BufferBuilder.SortState state);
}
