package honeydusk.compat.input;

import org.lwjgl.glfw.GLFW;

// a press of a mouse button over a menu, as 1.21.9 and later hand it to a screen; 1.21.1 hands over its parts
public record MouseButtonEvent(double x, double y, MouseButtonInfo buttonInfo) {
    public MouseButtonEvent(double x, double y, int button) {
        this(x, y, new MouseButtonInfo(button, Modifiers.now()));
    }

    public int button() { return buttonInfo.button(); }

    public int modifiers() { return buttonInfo.modifiers(); }

    public boolean hasShiftDown() { return (modifiers() & GLFW.GLFW_MOD_SHIFT) != 0; }

    public boolean hasControlDown() { return (modifiers() & (net.minecraft.client.Minecraft.ON_OSX ? GLFW.GLFW_MOD_SUPER : GLFW.GLFW_MOD_CONTROL)) != 0; }

    public boolean hasAltDown() { return (modifiers() & GLFW.GLFW_MOD_ALT) != 0; }
}
