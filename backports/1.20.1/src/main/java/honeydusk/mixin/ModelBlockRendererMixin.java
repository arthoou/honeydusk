package honeydusk.mixin;

import honeydusk.render.LeafCulling;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

// 1.21.1 asks the block whether a face shows, for the game's block drawing and for Fabric's renderer alike
@Mixin(Block.class)
abstract class ModelBlockRendererMixin {
    @Redirect(require = 1, method = "shouldRenderFace", at = @At(value = "INVOKE", ordinal = 0,
            target = "Lnet/minecraft/world/level/BlockGetter;getBlockState(Lnet/minecraft/core/BlockPos;)Lnet/minecraft/world/level/block/state/BlockState;"))
    private static BlockState honeydusk$beside(BlockGetter level, BlockPos neighbor, BlockState state, BlockGetter same, BlockPos pos, Direction face, BlockPos sameNeighbor) {
        return level instanceof BlockAndTintGetter tinted ? LeafCulling.beside(tinted, state, face, neighbor) : level.getBlockState(neighbor);
    }
}
