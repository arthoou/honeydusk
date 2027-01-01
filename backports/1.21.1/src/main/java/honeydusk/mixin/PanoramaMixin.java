package honeydusk.mixin;

import honeydusk.gui.MenuPanorama;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.PanoramaRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(PanoramaRenderer.class)
abstract class PanoramaMixin {
    @Inject(method = "render", at = @At("HEAD"), cancellable = true)
    private void honeydusk$views(GuiGraphics graphics, int width, int height, float alpha, float partial, CallbackInfo info) {
        if (MenuPanorama.extract(graphics, width, height)) info.cancel();
    }
}