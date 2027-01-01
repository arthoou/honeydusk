package honeydusk.compat;

import net.minecraft.client.Minecraft;
import org.lwjgl.glfw.GLFW;

// What a menu asks the pointer to look like, put on the window once the frame is drawn, as 1.21.9 and later do. With
// nothing asked the window shows the arrow again.
public final class Cursors {
    private static CursorType asked, shown = CursorType.DEFAULT;

    private Cursors() {}

    public static void request(CursorType type) { asked = type; }

    // at the end of a frame drawn with a screen open; Honeydusk's own themes may stand in for the shape asked
    public static void apply(java.util.function.UnaryOperator<CursorType> theme) {
        CursorType wanted = asked == null ? CursorType.DEFAULT : asked;
        asked = null;
        wanted = theme.apply(wanted);
        if (wanted == null) wanted = CursorType.DEFAULT;
        if (wanted.equals(shown)) return;
        shown = wanted;
        long window = Minecraft.getInstance().getWindow().getWindow();
        GLFW.glfwSetCursor(window, wanted.handle() == 0L ? 0L : CursorTypes.handle(wanted));
    }

    // with no screen open the game's own pointer (hidden while playing) is left alone
    public static void reset() {
        asked = null;
        if (shown.equals(CursorType.DEFAULT)) return;
        shown = CursorType.DEFAULT;
        GLFW.glfwSetCursor(Minecraft.getInstance().getWindow().getWindow(), 0L);
    }
}
