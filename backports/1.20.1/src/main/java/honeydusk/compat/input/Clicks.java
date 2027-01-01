package honeydusk.compat.input;

import net.minecraft.Util;

// whether a press comes soon enough after the last one of the same button to count as a double click (1.21.9 says so itself)
public final class Clicks {
    private static long last;
    private static int lastButton = -1;

    private Clicks() {}

    public static boolean doubled(int button) {
        long now = Util.getMillis();
        boolean twice = button == lastButton && now - last < 250L;
        last = now;
        lastButton = button;
        return twice;
    }
}
