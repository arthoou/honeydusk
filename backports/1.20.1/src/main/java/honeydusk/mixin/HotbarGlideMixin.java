package honeydusk.mixin;

import honeydusk.gui.HotbarGlide;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.Gui;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

// the second picture of the hotbar is the frame round the chosen slot
@Mixin(Gui.class)
abstract class HotbarGlideMixin {
    // 1.20.1 cuts the frame from the sheet of widgets
    @Redirect(method = "renderHotbar", require = 1, at = @At(value = "INVOKE", ordinal = 1,
            target = "Lnet/minecraft/client/gui/GuiGraphics;blit(Lnet/minecraft/resources/ResourceLocation;IIIIII)V"))
    private void honeydusk$glide(GuiGraphics graphics, ResourceLocation sheet, int x, int y, int u, int v, int wide, int tall) {
        float at = HotbarGlide.at(x);
        graphics.pose().pushPose();
        graphics.pose().translate(at - x, 0.0f, 0.0f);
        graphics.blit(sheet, x, y, u, v, wide, tall);
        graphics.pose().popPose();
    }
}
