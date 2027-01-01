package honeydusk.compat;

import com.mojang.blaze3d.platform.Window;
import net.minecraft.client.Minecraft;

// where the pointer is in the scaled units menus are laid out in (MouseHandler.getScaledXPos and getScaledYPos of 1.21.9)
public final class Mouse {
    private Mouse() {}

    public static double scaledX(Window window) {
        return Minecraft.getInstance().mouseHandler.xpos() * window.getGuiScaledWidth() / window.getScreenWidth();
    }

    public static double scaledY(Window window) {
        return Minecraft.getInstance().mouseHandler.ypos() * window.getGuiScaledHeight() / window.getScreenHeight();
    }
}
