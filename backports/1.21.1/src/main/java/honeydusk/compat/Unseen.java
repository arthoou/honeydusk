package honeydusk.compat;

// While a creature is drawn only to learn its shape (for its shadow, or the tiles it comes apart into), what other mods draw
// along with it straight to the screen or into the game's own buffers, like a speech bubble, must not be seen.
public final class Unseen {
    private static int deep;

    private Unseen() {}

    public static void begin() { deep++; }

    public static void end() { deep--; }

    public static boolean on() { return deep > 0 && com.mojang.blaze3d.systems.RenderSystem.isOnRenderThread(); }
}
