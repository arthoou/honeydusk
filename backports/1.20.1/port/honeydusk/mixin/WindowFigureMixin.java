package honeydusk.mixin;

import honeydusk.gui.WindowPop;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArgs;
import org.spongepowered.asm.mixin.injection.invoke.arg.Args;

// 1.21.1 draws the figure in the window's growing pose already; only its cut, made on the screen, is grown by hand
@Mixin(InventoryScreen.class)
abstract class WindowFigureMixin {
    @ModifyArgs(require = 0, method = "renderEntityInInventoryFollowsMouse", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/GuiGraphics;enableScissor(IIII)V"))
    private static void honeydusk$cut(Args args) {
        args.set(0, WindowPop.x(args.<Integer>get(0)));
        args.set(1, WindowPop.y(args.<Integer>get(1)));
        args.set(2, WindowPop.x(args.<Integer>get(2)));
        args.set(3, WindowPop.y(args.<Integer>get(3)));
    }
}
