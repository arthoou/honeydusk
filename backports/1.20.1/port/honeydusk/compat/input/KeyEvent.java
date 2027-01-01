package honeydusk.compat.input;

import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import org.lwjgl.glfw.GLFW;

// a key pressed or let go over a menu, as 1.21.9 and later hand it to a screen
public record KeyEvent(int key, int scancode, int modifiers) {
    public int input() { return key; }

    public boolean hasShiftDown() { return (modifiers & GLFW.GLFW_MOD_SHIFT) != 0; }

    public boolean hasControlDown() { return (modifiers & (Minecraft.ON_OSX ? GLFW.GLFW_MOD_SUPER : GLFW.GLFW_MOD_CONTROL)) != 0; }

    public boolean hasAltDown() { return (modifiers & GLFW.GLFW_MOD_ALT) != 0; }

    public boolean isEscape() { return key == GLFW.GLFW_KEY_ESCAPE; }

    public boolean isConfirmation() { return key == GLFW.GLFW_KEY_ENTER || key == GLFW.GLFW_KEY_SPACE || key == GLFW.GLFW_KEY_KP_ENTER; }

    public boolean isSelection() { return key == GLFW.GLFW_KEY_ENTER || key == GLFW.GLFW_KEY_SPACE || key == GLFW.GLFW_KEY_KP_ENTER; }

    public boolean isCycleFocus() { return key == GLFW.GLFW_KEY_TAB; }

    public boolean isLeft() { return key == GLFW.GLFW_KEY_LEFT; }

    public boolean isRight() { return key == GLFW.GLFW_KEY_RIGHT; }

    public boolean isUp() { return key == GLFW.GLFW_KEY_UP; }

    public boolean isDown() { return key == GLFW.GLFW_KEY_DOWN; }

    public boolean isPaste() { return Screen.isPaste(key); }

    public boolean isCopy() { return Screen.isCopy(key); }

    public boolean isCut() { return Screen.isCut(key); }

    public boolean isSelectAll() { return Screen.isSelectAll(key); }

    public boolean matches(KeyMapping mapping) { return mapping.matches(key, scancode); }
}
