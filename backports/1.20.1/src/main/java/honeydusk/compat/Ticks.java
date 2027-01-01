package honeydusk.compat;

import net.minecraft.client.Minecraft;
import net.minecraft.world.level.Level;

// the game's clock as 1.20.3 and later ask for it. 1.20.1 cannot freeze or speed up its ticks, so they always run at twenty
// a second, and the part of a tick a frame is in comes from the game itself
public final class Ticks {
    private Ticks() {}

    public static float partial() { return Minecraft.getInstance().getFrameTime(); }

    public static boolean runsNormally(Level level) { return true; }

    public static float tickrate(Level level) { return 20.0f; }

    public static float millisecondsPerTick(Level level) { return 50.0f; }
}
