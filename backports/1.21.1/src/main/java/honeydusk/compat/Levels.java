package honeydusk.compat;

import net.minecraft.world.level.Level;

// what a level answers from 1.21.2 on that 1.21.1 works out in other places
public final class Levels {
    private Levels() {}

    // whether it rains and snows there: a sky overhead, no ceiling, and not the End
    public static boolean canHaveWeather(Level level) {
        return level.dimensionType().hasSkyLight() && !level.dimensionType().hasCeiling() && level.dimension() != Level.END;
    }
}
