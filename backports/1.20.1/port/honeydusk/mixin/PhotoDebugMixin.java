package honeydusk.mixin;

import honeydusk.photo.PhotoMode;
import net.minecraft.client.gui.components.DebugScreenOverlay;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// photo mode keeps the screen clear of the debug screen as well
@Mixin(DebugScreenOverlay.class)
abstract class PhotoDebugMixin {
    @Inject(method = "render", at = @At("HEAD"), cancellable = true)
    private void honeydusk$clear(CallbackInfo info) {
        if (PhotoMode.on()) info.cancel();
    }
}
