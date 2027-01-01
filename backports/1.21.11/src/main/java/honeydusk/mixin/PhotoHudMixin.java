package honeydusk.mixin;

import honeydusk.photo.PhotoMode;
import net.minecraft.client.gui.Gui;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Gui.class)
abstract class PhotoHudMixin {
    @Inject(method = {"renderSavingIndicator", "renderDebugOverlay"}, at = @At("HEAD"), cancellable = true)
    private void honeydusk$clear(CallbackInfo info) {
        if (PhotoMode.on()) info.cancel();
    }
}
