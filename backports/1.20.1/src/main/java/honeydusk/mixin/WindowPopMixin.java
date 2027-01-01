package honeydusk.mixin;

import honeydusk.gui.WindowPop;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// 1.21.1 draws a window's slots, labels and carried item after its panel and buttons, inside a pose of their own
@Mixin(AbstractContainerScreen.class)
abstract class WindowPopMixin {
    @Inject(require = 0, method = "render", at = @At(value = "INVOKE", ordinal = 0, target = "Lcom/mojang/blaze3d/vertex/PoseStack;pushPose()V"))
    private void honeydusk$open(GuiGraphics graphics, int mouseX, int mouseY, float partial, CallbackInfo info) {
        WindowPop.contents(this, graphics.pose(), graphics.guiWidth(), graphics.guiHeight());
    }

    @Inject(require = 0, method = "render", at = @At("TAIL"))
    private void honeydusk$opened(GuiGraphics graphics, int mouseX, int mouseY, float partial, CallbackInfo info) {
        graphics.pose().popPose();
        WindowPop.rest();
    }
}
