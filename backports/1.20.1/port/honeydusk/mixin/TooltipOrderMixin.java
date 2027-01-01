package honeydusk.mixin;

import honeydusk.hud.Peek;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(GuiGraphics.class)
abstract class TooltipOrderMixin {
    @ModifyVariable(require = 1, method = "renderTooltipInternal", at = @At("HEAD"), argsOnly = true)
    private List<ClientTooltipComponent> honeydusk$order(List<ClientTooltipComponent> parts) { return Peek.last(parts); }
}
