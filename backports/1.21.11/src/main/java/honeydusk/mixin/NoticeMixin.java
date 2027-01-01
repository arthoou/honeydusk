package honeydusk.mixin;

import honeydusk.gui.Notice;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.Gui;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Gui.class)
abstract class NoticeMixin {
    @Inject(require = 0, method = "render", at = @At("TAIL"))
    private void honeydusk$notice(GuiGraphics graphics, DeltaTracker delta, CallbackInfo info) {
        Notice.draw(graphics, graphics.guiWidth());
    }
}
