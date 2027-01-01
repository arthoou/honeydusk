package honeydusk.mixin;

import honeydusk.gui.HotbarGlide;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.Gui;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

// the second sprite of the hotbar is the frame round the chosen slot
@Mixin(Gui.class)
abstract class HotbarGlideMixin {
    @Redirect(method = "renderItemHotbar", require = 0, at = @At(value = "INVOKE", ordinal = 1,
            target = "Lnet/minecraft/client/gui/GuiGraphics;blitSprite(Lnet/minecraft/resources/ResourceLocation;IIII)V"))
    private void honeydusk$glide(GuiGraphics graphics, ResourceLocation sprite, int x, int y, int wide, int tall) {
        float at = HotbarGlide.at(x);
        graphics.pose().pushPose();
        graphics.pose().translate(at - x, 0.0f, 0.0f);
        graphics.blitSprite(sprite, x, y, wide, tall);
        graphics.pose().popPose();
    }
}
