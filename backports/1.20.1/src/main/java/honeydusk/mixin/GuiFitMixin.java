package honeydusk.mixin;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GameRenderer.class)
abstract class GuiFitMixin {
    // a window that was made smaller from code tells the interface only a frame later, and cuts laid out for the old size crash the game
    @Inject(method = "render", at = @At("HEAD"))
    private void honeydusk$fit(float partialTick, long nanos, boolean advance, CallbackInfo info) {
        var game = Minecraft.getInstance();
        var window = game.getWindow();
        int scale = (int) window.getGuiScale();
        if (scale <= 0 || -Math.floorDiv(-window.getWidth(), scale) == window.getGuiScaledWidth() && -Math.floorDiv(-window.getHeight(), scale) == window.getGuiScaledHeight()) return;
        game.resizeDisplay();
    }
}
