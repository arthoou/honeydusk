package honeydusk.mixin;

import com.mojang.blaze3d.systems.RenderSystem;
import honeydusk.render.FrameDelay;
import honeydusk.render.FramePace;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// 1.21.11 reads the input for the next frame at the end of flipFrame, where 26.1 does it at the top of its loop
@Mixin(value = RenderSystem.class, remap = false)
abstract class FrameInputMixin {
    @Inject(method = "flipFrame", at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/systems/RenderSystem;pollEvents()V", ordinal = 1))
    private static void honeydusk$beforeInput(CallbackInfo info) {
        FramePace.beforeInput();
        FrameDelay.read();
    }
}
