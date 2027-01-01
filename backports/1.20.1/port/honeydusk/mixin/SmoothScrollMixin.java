package honeydusk.mixin;

import honeydusk.gui.ScrollGlide;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractSelectionList;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(AbstractSelectionList.class)
abstract class SmoothScrollMixin {
    @Shadow private double scrollAmount;
    @Shadow @Final protected int itemHeight;
    @Unique private final ScrollGlide honeydusk$glide = new ScrollGlide();

    @Shadow public abstract void setClampedScrollAmount(double amount);
    @Shadow public abstract int getMaxScroll();
    @Shadow protected abstract boolean scrollbarVisible();

    @Inject(require = 0, method = "mouseScrolled", at = @At("HEAD"), cancellable = true)
    private void honeydusk$wheel(double x, double y, double across, double down, CallbackInfoReturnable<Boolean> info) {
        if (honeydusk$glide.wheel(scrollAmount, getMaxScroll(), down, itemHeight / 2.0, scrollbarVisible())) info.setReturnValue(true);
    }

    @Inject(require = 0, method = "renderWidget", at = @At("HEAD"))
    private void honeydusk$rolled(GuiGraphics graphics, int mouseX, int mouseY, float partial, CallbackInfo info) {
        honeydusk$glide.frame(scrollAmount, getMaxScroll(), this::setClampedScrollAmount);
    }

    @Inject(require = 0, method = "setClampedScrollAmount", at = @At("HEAD"))
    private void honeydusk$moved(double amount, CallbackInfo info) { honeydusk$glide.moved(amount, scrollAmount); }
}
