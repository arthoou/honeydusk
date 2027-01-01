package honeydusk.mixin.neoforge;

import honeydusk.render.LeafCulling;
import net.minecraft.client.renderer.block.ModelBlockRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

// the form NeoForge has beside the game's, which is told the place of the block as well
@Mixin(ModelBlockRenderer.class)
abstract class ModelBlockRendererNeoForgeMixin {
    @Redirect(require = 0, method = "shouldRenderFace(Lnet/minecraft/world/level/BlockAndTintGetter;Lnet/minecraft/core/BlockPos;"
            + "Lnet/minecraft/world/level/block/state/BlockState;ZLnet/minecraft/core/Direction;Lnet/minecraft/core/BlockPos;)Z",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/BlockAndTintGetter;getBlockState(Lnet/minecraft/core/BlockPos;)"
            + "Lnet/minecraft/world/level/block/state/BlockState;"))
    private static BlockState honeydusk$besideAt(BlockAndTintGetter level, BlockPos neighbor, BlockAndTintGetter same, BlockPos pos, BlockState state,
                                                 boolean cull, Direction face, BlockPos sameNeighbor) {
        return LeafCulling.beside(level, state, face, neighbor);
    }
}
