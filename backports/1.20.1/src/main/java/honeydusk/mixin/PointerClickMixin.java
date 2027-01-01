package honeydusk.mixin;

import honeydusk.gui.Pointers;
import net.minecraft.client.MouseHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(MouseHandler.class)
abstract class PointerClickMixin {
    @Inject(method = "onPress", at = @At("HEAD"))
    private void honeydusk$pressed(long handle, int button, int action, int modifiers, CallbackInfo info) {
        if (action == 1) Pointers.pressed();
    }
}
