package honeydusk.mixin;

import honeydusk.HoneyduskOptions;
import honeydusk.render.FrameDelay;
import honeydusk.render.FramePace;

import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Minecraft.class)
abstract class FramePaceMixin {
    @Inject(method = "runTick", at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/platform/Window;updateDisplay()V"))
    private void honeydusk$beforeSubmit(boolean advance, CallbackInfo info) {
        honeydusk.gpu.Gpu.frame();
        FrameDelay.ends();
        FramePace.beforeSubmit();
    }

    @Inject(method = "runTick", at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/platform/Window;updateDisplay()V", shift = At.Shift.AFTER))
    private void honeydusk$afterSubmit(boolean advance, CallbackInfo info) {
        FramePace.afterSubmit();
        honeydusk.compat.Stream.frame();
    }

    @Redirect(method = "runTick", at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/systems/RenderSystem;limitDisplayFPS(I)V"))
    private void honeydusk$limit(int rate) {
        if (HoneyduskOptions.evenFrames()) FramePace.limit(rate);
        else com.mojang.blaze3d.systems.RenderSystem.limitDisplayFPS(rate);
    }
}
