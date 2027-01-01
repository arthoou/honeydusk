package honeydusk;

public final class Platform {
    // Sodium draws the land and the creatures itself wherever it is installed
    public static final boolean SODIUM = present("net/caffeinemc/mods/sodium/client/SodiumClientMod.class");
    public static final boolean TERRAIN_RENDERER = !SODIUM && present("honeydusk/render/TerrainBatches.class");
    // Fabric API has a renderer of its own for the blocks of the land
    public static final boolean INDIGO = present("net/fabricmc/fabric/impl/client/indigo/renderer/render/AltModelBlockRendererImpl.class");
    public static final boolean NEOFORGE = neoForgeRunning();
    // Forge, which the original has no build for
    public static final boolean FORGE = !NEOFORGE && present("net/minecraftforge/fml/common/Mod.class");
    // it shows on the hunger bar what the food in hand gives
    public static final boolean APPLE_SKIN = present("squeek/appleskin/ModConfig.class");

    private static boolean neoForgeRunning() {
        try {
            Class<?> loader = Class.forName("net.neoforged.fml.loading.FMLLoader", false, Platform.class.getClassLoader());
            java.lang.reflect.Method current;
            try {
                current = loader.getMethod("getCurrentOrNull");
            } catch (NoSuchMethodException olderLoader) {
                try {
                    current = loader.getMethod("getCurrent");
                } catch (NoSuchMethodException oldestLoader) {
                    // the loaders of 1.21 have no instance to ask for, the class being there is enough
                    return true;
                }
            }
            return current.invoke(null) != null;
        } catch (ReflectiveOperationException | LinkageError | RuntimeException unavailable) {
            return false;
        }
    }

    private static boolean present(String file) { return Platform.class.getClassLoader().getResource(file) != null; }
}
