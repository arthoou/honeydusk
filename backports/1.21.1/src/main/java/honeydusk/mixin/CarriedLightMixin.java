package honeydusk.mixin;

import honeydusk.light.DynamicLights;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LevelRenderer.class)
abstract class CarriedLightMixin {
    // carried light only ever raises the block light, so raising the game's answer is raising what it is made from
    @Inject(require = 1, method = "getLightColor(Lnet/minecraft/world/level/BlockAndTintGetter;Lnet/minecraft/world/level/block/state/BlockState;"
            + "Lnet/minecraft/core/BlockPos;)I", at = @At("RETURN"), cancellable = true)
    private static void honeydusk$carried(BlockAndTintGetter level, BlockState state, BlockPos pos, CallbackInfoReturnable<Integer> light) {
        // the land is lit in its shader, only what is lit on the processor takes carried light here
        if (!(level instanceof ClientLevel)) return;
        int stored = light.getReturnValueI(), raised = DynamicLights.raise(stored, pos);
        if (raised != stored) light.setReturnValue(raised);
    }
}
