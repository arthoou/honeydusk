package honeydusk.mixin.neoforge;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.HitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import honeydusk.visuals.Crumbs;

@Mixin(ClientLevel.class)
// the forms of these methods that NeoForge has beside the game's own; Mixins applies this only on NeoForge
abstract class CrumbsLevelNeoForgeMixin {
    // NeoForge digs through a method of its own
    @Inject(require = 0, method = "addBreakingBlockEffect(Lnet/minecraft/core/BlockPos;Lnet/minecraft/core/Direction;Lnet/minecraft/world/phys/HitResult;)V", at = @At("HEAD"), cancellable = true)
    private void honeydusk$chipsAt(BlockPos pos, Direction side, HitResult hit, CallbackInfo info) {
        var level = (ClientLevel) (Object) this;
        if (level.getBlockState(pos).shouldSpawnTerrainParticles() && Crumbs.chips(level, pos, side, level.getBlockState(pos))) info.cancel();
    }
}
