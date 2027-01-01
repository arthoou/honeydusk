package honeydusk.mixin;

import honeydusk.gui.DebugInfo;
import honeydusk.gui.Shimmer;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.DebugScreenOverlay;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(DebugScreenOverlay.class)
abstract class DebugShimmerMixin {
    @Redirect(require = 0, method = "renderLines", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/gui/GuiGraphics;drawString(Lnet/minecraft/client/gui/Font;Ljava/lang/String;IIIZ)V"))
    private void honeydusk$shimmer(GuiGraphics graphics, Font font, String line, int left, int top, int color, boolean shadow) {
        if (line.startsWith(DebugInfo.SHIMMER)) Shimmer.line(graphics, font, line.substring(DebugInfo.SHIMMER.length()), left, top, shadow);
        else graphics.drawString(font, line, left, top, color, shadow);
    }
}
