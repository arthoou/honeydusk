package honeydusk.mixin;

import honeydusk.compat.Cursors;
import honeydusk.gui.Pointers;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

// once the menus of a frame are drawn: the pointer's trail, then the shape the menu asked for (or the theme's), as 1.21.9
// and later put it on the window at the same point
@Mixin(GameRenderer.class)
abstract class PointerMixin {
    @Redirect(method = "render", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/GuiGraphics;flush()V"))
    private void honeydusk$pointer(GuiGraphics graphics, DeltaTracker tracker, boolean world) {
        if (Minecraft.getInstance().screen != null) {
            Pointers.trail(graphics);
            graphics.flush();
            Cursors.apply(Pointers::themed);
        } else {
            graphics.flush();
            Cursors.reset();
        }
    }
}
