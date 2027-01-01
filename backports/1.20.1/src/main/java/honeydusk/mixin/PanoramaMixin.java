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
    // 1.20.1 draws the panorama straight to the screen, with no GuiGraphics handed over; the pictures are drawn with one of
    // their own, the size of the menus
    private void honeydusk$views(float partial, float alpha, CallbackInfo info) {
        var game = net.minecraft.client.Minecraft.getInstance();
        var graphics = new GuiGraphics(game, game.renderBuffers().bufferSource());
        if (MenuPanorama.extract(graphics, game.getWindow().getGuiScaledWidth(), game.getWindow().getGuiScaledHeight())) info.cancel();
        graphics.flush();
    }
}