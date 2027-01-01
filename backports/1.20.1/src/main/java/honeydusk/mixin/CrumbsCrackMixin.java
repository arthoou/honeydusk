package honeydusk.mixin;

import honeydusk.visuals.Crumbs;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.ParticleEngine;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// 1.21.1 chips a block being broken in the particle engine itself
@Mixin(ParticleEngine.class)
abstract class CrumbsCrackMixin {
    @Shadow protected ClientLevel level;

    @Inject(require = 1, method = "crack", at = @At("HEAD"), cancellable = true)
    private void honeydusk$chips(BlockPos pos, Direction side, CallbackInfo info) {
        var state = level.getBlockState(pos);
        if (state.getRenderShape() != net.minecraft.world.level.block.RenderShape.INVISIBLE && state.shouldSpawnParticlesOnBreak()
                && Crumbs.chips(level, pos, side, state)) info.cancel();
    }
}
