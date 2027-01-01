package honeydusk.mixin;

import honeydusk.gui.WindowPop;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// a container window draws its panel right after the dimmed world, so the growing pose starts there
@Mixin(AbstractContainerScreen.class)
abstract class WindowPanelMixin {
    @Inject(require = 0, method = "renderBackground", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/gui/screens/inventory/AbstractContainerScreen;renderBg(Lnet/minecraft/client/gui/GuiGraphics;FII)V"))
    private void honeydusk$panel(GuiGraphics graphics, int mouseX, int mouseY, float partial, CallbackInfo info) {
        WindowPop.panel(this, graphics.pose(), graphics.guiWidth(), graphics.guiHeight());
    }
}
