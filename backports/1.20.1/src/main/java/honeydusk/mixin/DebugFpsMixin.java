package honeydusk.mixin;

import honeydusk.gui.DebugInfo;
import java.util.List;
import net.minecraft.client.gui.components.DebugScreenOverlay;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(DebugScreenOverlay.class)
abstract class DebugFpsMixin {
    @Inject(method = "getGameInformation", at = @At("RETURN"))
    private void honeydusk$lines(CallbackInfoReturnable<List<String>> lines) {
        List<String> shown = lines.getReturnValue();
        var more = DebugInfo.lines();
        // the game's list is usually a plain list, but a fixed one is copied before it grows
        try {
            shown.addAll(1, more);
        } catch (UnsupportedOperationException fixed) {
            var grown = new java.util.ArrayList<>(shown);
            grown.addAll(1, more);
            lines.setReturnValue(grown);
        }
    }
}
