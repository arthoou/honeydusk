package honeydusk.mixin;

import com.mojang.blaze3d.systems.RenderSystem;
import honeydusk.compat.Stream;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = RenderSystem.class, remap = false)
abstract class StreamFrameMixin {
    @Inject(method = "flipFrame", at = @At("HEAD"))
    private static void honeydusk$frame(CallbackInfo info) {
        Stream.frame();
    }
}
