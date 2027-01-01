package honeydusk.mixin;

import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.client.renderer.block.ModelBlockRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;
import honeydusk.render.LeafCulling;

// asked for every side of every block, so these stand in for a call of the game's and make no objects
@Mixin(ModelBlockRenderer.class)
abstract class ModelBlockRendererMixin {
    private static final String BESIDE = "Lnet/minecraft/world/level/BlockAndTintGetter;getBlockState(Lnet/minecraft/core/BlockPos;)"
            + "Lnet/minecraft/world/level/block/state/BlockState;";

    // in 1.21.11 the check is static and is also told whether faces are culled at all
    @Redirect(require = 1, method = "shouldRenderFace(Lnet/minecraft/world/level/BlockAndTintGetter;Lnet/minecraft/world/level/block/state/BlockState;"
            + "ZLnet/minecraft/core/Direction;Lnet/minecraft/core/BlockPos;)Z", at = @At(value = "INVOKE", target = BESIDE))
    private static BlockState honeydusk$beside(BlockAndTintGetter level, BlockPos neighbor, BlockAndTintGetter same, BlockState state, boolean cull,
                                               Direction face, BlockPos sameNeighbor) {
        return LeafCulling.beside(level, state, face, neighbor);
    }
}
