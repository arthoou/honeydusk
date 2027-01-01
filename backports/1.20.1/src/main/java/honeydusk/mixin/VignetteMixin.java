package honeydusk.mixin;

import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

// a black vignette darkens nothing, so its picture across the whole screen is not drawn
@Mixin(Gui.class)
abstract class VignetteMixin {
    @Unique private boolean honeydusk$black;

    @Redirect(method = "renderVignette", at = @At(value = "INVOKE", ordinal = 0, target = "Lnet/minecraft/client/gui/GuiGraphics;setColor(FFFF)V"))
    private void honeydusk$border(GuiGraphics graphics, float red, float green, float blue, float alpha) { honeydusk$color(graphics, red, green, blue, alpha); }

    @Redirect(method = "renderVignette", at = @At(value = "INVOKE", ordinal = 1, target = "Lnet/minecraft/client/gui/GuiGraphics;setColor(FFFF)V"))
    private void honeydusk$dark(GuiGraphics graphics, float red, float green, float blue, float alpha) { honeydusk$color(graphics, red, green, blue, alpha); }

    @Unique
    private void honeydusk$color(GuiGraphics graphics, float red, float green, float blue, float alpha) {
        honeydusk$black = red <= 0.0f && green <= 0.0f && blue <= 0.0f;
        graphics.setColor(red, green, blue, alpha);
    }

    @Redirect(method = "renderVignette", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/GuiGraphics;blit(Lnet/minecraft/resources/ResourceLocation;IIIFFIIII)V"))
    private void honeydusk$skip(GuiGraphics graphics, ResourceLocation picture, int x, int y, int z, float u, float v, int wide, int tall, int pictureWide, int pictureTall) {
        if (!honeydusk$black) graphics.blit(picture, x, y, z, u, v, wide, tall, pictureWide, pictureTall);
    }
}
