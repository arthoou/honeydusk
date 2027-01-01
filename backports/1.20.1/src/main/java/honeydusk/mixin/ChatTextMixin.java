package honeydusk.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.client.GuiMessage;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.ChatComponent;
import net.minecraft.util.FormattedCharSequence;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import honeydusk.visuals.ChatArrival;

@Mixin(ChatComponent.class)
abstract class ChatTextMixin {
    // each chat line's words, drawn with the line they belong to
    @WrapOperation(require = 0, method = "render", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/GuiGraphics;"
            + "drawString(Lnet/minecraft/client/gui/Font;Lnet/minecraft/util/FormattedCharSequence;III)I"))
    private int honeydusk$arrive(GuiGraphics graphics, Font font, FormattedCharSequence message, int x, int y, int color,
                                 Operation<Integer> draw, @Local GuiMessage.Line line) {
        ChatArrival.line(line.addedTime());
        return ChatArrival.draw(graphics, font, message, x, y, color, draw);
    }
}
