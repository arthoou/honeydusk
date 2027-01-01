package honeydusk.mixin;

import honeydusk.gui.MenuPanorama;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Screen.class)
abstract class ScreenBlurMixin {
    @Inject(method = "renderBlurredBackground", at = @At("HEAD"), cancellable = true)
    private void honeydusk$sharp(GuiGraphics graphics, CallbackInfo info) {
        if (Minecraft.getInstance().level == null && MenuPanorama.on()) info.cancel();
    }
}