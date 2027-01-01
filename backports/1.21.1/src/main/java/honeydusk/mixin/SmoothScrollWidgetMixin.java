package honeydusk.mixin;

import honeydusk.gui.ScrollGlide;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractScrollWidget;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

// text boxes that scroll glide the same way lists do
@Mixin(AbstractScrollWidget.class)
abstract class SmoothScrollWidgetMixin {
    @Shadow private double scrollAmount;
    @Unique private final ScrollGlide honeydusk$glide = new ScrollGlide();

    @Shadow protected abstract void setScrollAmount(double amount);
    @Shadow protected abstract int getMaxScrollAmount();
    @Shadow protected abstract boolean scrollbarVisible();
    @Shadow protected abstract double scrollRate();

    @Inject(require = 0, method = "mouseScrolled", at = @At("HEAD"), cancellable = true)
    private void honeydusk$wheel(double x, double y, double across, double down, CallbackInfoReturnable<Boolean> info) {
        if (honeydusk$glide.wheel(scrollAmount, getMaxScrollAmount(), down, scrollRate(), scrollbarVisible())) info.setReturnValue(true);
    }

    @Inject(require = 0, method = "renderWidget", at = @At("HEAD"))
    private void honeydusk$rolled(GuiGraphics graphics, int mouseX, int mouseY, float partial, CallbackInfo info) {
        honeydusk$glide.frame(scrollAmount, getMaxScrollAmount(), this::setScrollAmount);
    }

    @Inject(require = 0, method = "setScrollAmount", at = @At("HEAD"))
    private void honeydusk$moved(double amount, CallbackInfo info) { honeydusk$glide.moved(amount, scrollAmount); }
}
