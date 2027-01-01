package honeydusk.mixin;

import honeydusk.gui.BoxPeek;
import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.minecraft.client.gui.screens.inventory.tooltip.DefaultTooltipPositioner;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.inventory.tooltip.TooltipComponent;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(AbstractContainerScreen.class)
abstract class ShulkerPeekMixin {
    @Shadow protected Slot hoveredSlot;

    @Redirect(require = 0, method = "renderTooltip", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/GuiGraphics;"
            + "setTooltipForNextFrame(Lnet/minecraft/client/gui/Font;Ljava/util/List;Ljava/util/Optional;IILnet/minecraft/resources/Identifier;)V"))
    private void honeydusk$peek(GuiGraphics graphics, Font font, List<Component> lines, Optional<TooltipComponent> image, int x, int y,
                                Identifier style) { boolean focused = false;
        if (!honeydusk$peeked(graphics, font, lines, x, y, style, focused)) graphics.setTooltipForNextFrame(font, lines, image, x, y, style);
    }

    @Redirect(require = 0, method = "renderTooltip", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/GuiGraphics;"
            + "setTooltipForNextFrame(Lnet/minecraft/client/gui/Font;Ljava/util/List;Ljava/util/Optional;"
            + "Lnet/minecraft/world/item/ItemStack;IILnet/minecraft/resources/Identifier;)V"))
    private void honeydusk$peekWithStack(GuiGraphics graphics, Font font, List<Component> lines, Optional<TooltipComponent> image, ItemStack stack,
                                         int x, int y,
                                         Identifier style) { boolean focused = false;
        if (honeydusk$peeked(graphics, font, lines, x, y, style, focused)) return;
        try {
            if (honeydusk$withStack == null) {
                honeydusk$withStack = MethodHandles.lookup().findVirtual(GuiGraphics.class, "setTooltipForNextFrame", MethodType.methodType(void.class,
                        Font.class, List.class, Optional.class, ItemStack.class, int.class, int.class, Identifier.class));
            }
            honeydusk$withStack.invoke(graphics, font, lines, image, stack, x, y, style);
        } catch (Throwable absent) {
            graphics.setTooltipForNextFrame(font, lines, image, x, y, style);
        }
    }

    @Unique private static MethodHandle honeydusk$withStack;

    // the form Forge has: the stack goes along and the style is read from it
    @Redirect(require = 0, method = "renderTooltip", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/GuiGraphics;"
            + "setTooltipForNextFrame(Lnet/minecraft/client/gui/Font;Ljava/util/List;Ljava/util/Optional;Lnet/minecraft/world/item/ItemStack;II)V"))
    private void honeydusk$peekOnForge(GuiGraphics graphics, Font font, List<Component> lines, Optional<TooltipComponent> image, ItemStack stack, int x, int y) {
        if (honeydusk$peeked(graphics, font, lines, x, y, stack.get(net.minecraft.core.component.DataComponents.TOOLTIP_STYLE), false)) return;
        try {
            if (honeydusk$forForge == null) {
                honeydusk$forForge = MethodHandles.lookup().findVirtual(GuiGraphics.class, "setTooltipForNextFrame", MethodType.methodType(void.class,
                        Font.class, List.class, Optional.class, ItemStack.class, int.class, int.class));
            }
            honeydusk$forForge.invoke(graphics, font, lines, image, stack, x, y);
        } catch (Throwable absent) {
            graphics.setTooltipForNextFrame(font, lines, image, x, y, stack.get(net.minecraft.core.component.DataComponents.TOOLTIP_STYLE));
        }
    }

    @Unique private static MethodHandle honeydusk$forForge;

    @Unique
    private boolean honeydusk$peeked(GuiGraphics graphics, Font font, List<Component> lines, int x, int y, Identifier style, boolean focused) {
        var peek = hoveredSlot == null || lines.isEmpty() ? null : BoxPeek.of(hoveredSlot.getItem());
        if (peek == null) return false;
        List<ClientTooltipComponent> parts = new ArrayList<>();
        parts.add(ClientTooltipComponent.create(lines.get(0).getVisualOrderText()));
        parts.add(peek);
        ((TooltipPartsInvoker) graphics).honeydusk$tooltip(font, parts, x, y, DefaultTooltipPositioner.INSTANCE, style, focused);
        return true;
    }
}
