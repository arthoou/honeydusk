package honeydusk.mixin;

import honeydusk.gui.BoxPeek;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.minecraft.client.gui.screens.inventory.tooltip.DefaultTooltipPositioner;
import net.minecraft.network.chat.Component;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.inventory.tooltip.TooltipComponent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

// a shulker box's tooltip shows what is in it, its name above (the NeoForge form of the call lives in its own mixin)
@Mixin(AbstractContainerScreen.class)
public abstract class ShulkerPeekMixin {
    @Shadow protected Slot hoveredSlot;

    @Redirect(require = 0, method = "renderTooltip", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/GuiGraphics;"
            + "renderTooltip(Lnet/minecraft/client/gui/Font;Ljava/util/List;Ljava/util/Optional;II)V"))
    private void honeydusk$peek(GuiGraphics graphics, Font font, List<Component> lines, Optional<TooltipComponent> image, int x, int y) {
        if (!honeydusk$peeked(graphics, font, lines, x, y)) graphics.renderTooltip(font, lines, image, x, y);
    }

    @Unique
    public boolean honeydusk$peeked(GuiGraphics graphics, Font font, List<Component> lines, int x, int y) {
        var peek = hoveredSlot == null || lines.isEmpty() ? null : BoxPeek.of(hoveredSlot.getItem());
        if (peek == null) return false;
        List<ClientTooltipComponent> parts = new ArrayList<>();
        parts.add(ClientTooltipComponent.create(lines.get(0).getVisualOrderText()));
        parts.add(peek);
        ((TooltipPartsInvoker) graphics).honeydusk$tooltip(font, parts, x, y, DefaultTooltipPositioner.INSTANCE);
        return true;
    }
}
