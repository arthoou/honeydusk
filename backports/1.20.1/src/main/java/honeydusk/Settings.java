package honeydusk;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;
import net.minecraftforge.fml.loading.FMLPaths;

public final class Settings {
    public static int preset = 1;
    public static boolean halo = true, clouds = true, shading = true;
    private static final Properties props = new Properties();
    private static Path path;
    public static void load() {
        path = FMLPaths.CONFIGDIR.get().resolve("honeydusk-1201.properties");
        try {
            if (Files.exists(path)) try (var in = Files.newInputStream(path)) { props.load(in); }
            preset = Math.max(0, Math.min(3, Integer.parseInt(props.getProperty("preset", "1"))));
        } catch (Exception ignored) {}
        apply(preset);
        halo = Boolean.parseBoolean(props.getProperty("halo", Boolean.toString(halo)));
        clouds = Boolean.parseBoolean(props.getProperty("clouds", Boolean.toString(clouds)));
        shading = Boolean.parseBoolean(props.getProperty("shading", Boolean.toString(shading)));
    }
    public static void apply(int p) {
        preset = Math.floorMod(p, 4);
        halo = preset >= 1;
        clouds = preset >= 1;
        shading = preset >= 2;
    }
    public static void save() {
        props.setProperty("preset", "" + preset);
        props.setProperty("halo", "" + halo);
        props.setProperty("clouds", "" + clouds);
        props.setProperty("shading", "" + shading);
        try {
            Files.createDirectories(path.getParent());
            try (var out = Files.newOutputStream(path)) { props.store(out, "Honeydusk"); }
        } catch (Exception ignored) {}
    }
}
