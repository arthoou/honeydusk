package honeydusk.mixin;

import honeydusk.compat.HelperPlates;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.BossHealthOverlay;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(BossHealthOverlay.class)
abstract class HelperPlatesMixin {
    @Inject(require = 1, method = "render", at = @At("TAIL"))
    private void honeydusk$plates(GuiGraphics graphics, CallbackInfo info) {
        var gui = Minecraft.getInstance().gui;
        if (gui.getBossOverlay() == (Object) this) ((HelperPlates) gui).honeydusk$plates(graphics);
    }
}
