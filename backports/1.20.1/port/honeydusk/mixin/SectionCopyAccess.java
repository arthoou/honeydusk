package honeydusk.mixin;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

// the copy of a chunk a region of 1.21.1 reads its blocks from
@Mixin(targets = "net.minecraft.client.renderer.chunk.RenderChunk")
public interface SectionCopyAccess {
    @Invoker("getBlockState") BlockState honeydusk$state(BlockPos pos);
}
