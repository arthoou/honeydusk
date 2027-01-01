package honeydusk.compat;

import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import org.spongepowered.asm.mixin.MixinEnvironment;

// For checking a port: with -Dhoneydusk.audit=true every class a mixin of the game names is loaded at start, so a mixin that
// no longer finds its place fails right away. With -Dhoneydusk.shot=<seconds> the game, once in a world, waits that long,
// saves a screenshot and closes; -Dhoneydusk.shot.time=<ticks> sets the time of day first.
public final class Audit {
    private Audit() {}

    // called by the entry point of each loader
    public static void start() {
        if (Boolean.getBoolean("honeydusk.audit")) {
            MixinEnvironment.getCurrentEnvironment().audit();
            System.out.println("HONEYDUSK AUDIT DONE");
            if (Boolean.getBoolean("honeydusk.audit.exit")) System.exit(0);
        }
        int seconds = Integer.getInteger("honeydusk.shot", 0);
        if (seconds <= 0) return;
        var watcher = new Thread(() -> {
            try {
                var game = Minecraft.getInstance();
                while (game == null || game.level == null || game.player == null) {
                    Thread.sleep(500);
                    game = Minecraft.getInstance();
                }
                System.out.println("HONEYDUSK IN WORLD");
                // whether the game's options answer the settings screen: their choices for the arrows, their shares for the sliders
                if (Boolean.getBoolean("honeydusk.audit.options")) {
                    var seen = game;
                    seen.execute(() -> {
                        var options = seen.options;
                        var all = new net.minecraft.client.OptionInstance<?>[] {options.renderDistance(), options.simulationDistance(), options.framerateLimit(),
                                options.enableVsync(), options.inactivityFpsLimit(), options.gamma(), options.guiScale(), options.fov(), options.bobView(),
                                options.graphicsPreset(), options.ambientOcclusion(), options.vignette(), options.improvedTransparency(), options.cloudStatus(),
                                options.cloudRange(), options.weatherRadius(), options.particles(), options.cutoutLeaves(), options.biomeBlendRadius(),
                                options.chunkSectionFadeInTime(), options.prioritizeChunkUpdates(), options.entityDistanceScaling(), options.entityShadows(),
                                options.mipmapLevels(), options.textureFiltering(), options.maxAnisotropyBit()};
                        for (var option : all) {
                            var view = (honeydusk.gui.OptionView) (Object) option;
                            System.out.println("HONEYDUSK OPTION " + view.honeydusk$caption().getString() + " slides=" + view.honeydusk$slides()
                                    + " choices=" + view.honeydusk$choices().size() + " shown=" + view.honeydusk$text(option.get()).getString());
                        }
                    });
                }
                // a measuring run on the real graphics card keeps its window out of the way
                if (Boolean.getBoolean("honeydusk.shot.hidden")) {
                    var window = game.getWindow();
                    game.execute(() -> org.lwjgl.glfw.GLFW.glfwHideWindow(window.handle()));
                }
                long time = Long.getLong("honeydusk.shot.time", -1L);
                var server = game.getSingleplayerServer();
                if (time >= 0L && server != null) server.execute(() -> {
                    for (var level : server.getAllLevels()) level.setDayTime(time);
                });
                // the same commands the compare helper of the original runs, so both stand in the same place and weather
                String commands = System.getProperty("honeydusk.shot.commands", "");
                if (server != null && !commands.isBlank()) server.execute(() -> {
                    for (String command : commands.split(";")) server.getCommands().performPrefixedCommand(server.createCommandSourceStack(), command.strip());
                });
                Thread.sleep(seconds * 1000L);
                dumpClouds();
                String ab = System.getProperty("honeydusk.bench.ab", "");
                if (!ab.isBlank()) compare(game, ab.strip(), Integer.getInteger("honeydusk.bench.rounds", 10));
                // the frames a second the game counts, over ten seconds
                int sum = 0;
                for (int second = 0; second < 10; second++) {
                    Thread.sleep(1000L);
                    sum += net.minecraft.client.Minecraft.getInstance().getFps();
                }
                System.out.println("HONEYDUSK FPS " + sum / 10.0);
                var found = game;
                int shots = Integer.getInteger("honeydusk.shot.count", 1);
                for (int shot = 1; shot <= shots; shot++) {
                    String name = shots == 1 ? "honeydusk-test.png" : "honeydusk-test-" + shot + ".png";
                    found.execute(() -> Screenshot.grab(found.gameDirectory, name, found.getMainRenderTarget(), 1,
                            text -> System.out.println("HONEYDUSK SHOT " + text.getString())));
                    if (shot < shots) Thread.sleep(4000L);
                }
                Thread.sleep(4000L);
                found.execute(found::stop);
            } catch (InterruptedException ignored) {
            }
        }, "Honeydusk shot");
        watcher.setDaemon(true);
        watcher.start();
    }

    // one switch flipped back and forth in the same game, so the frames a second on and off are measured under the same load
    static void compare(Minecraft game, String what, int rounds) throws InterruptedException {
        double on = 0.0, off = 0.0;
        for (int round = 0; round < rounds; round++) {
            for (boolean state : round % 2 == 0 ? new boolean[] {true, false} : new boolean[] {false, true}) {
                game.execute(() -> flip(what, state));
                Thread.sleep(1500L);
                int sum = 0;
                for (int second = 0; second < 4; second++) {
                    Thread.sleep(1000L);
                    sum += game.getFps();
                }
                if (state) on += sum / 4.0;
                else off += sum / 4.0;
                System.out.println("HONEYDUSK AB " + what + " " + (state ? "on" : "off") + " " + sum / 4.0);
            }
        }
        System.out.printf(java.util.Locale.ROOT, "HONEYDUSK AB RESULT %s on=%.1f off=%.1f gain=%.1f%%%n", what, on / rounds, off / rounds, (on / off - 1.0) * 100.0);
        game.execute(() -> flip(what, true));
    }

    private static void flip(String what, boolean on) {
        switch (what) {
            case "stream" -> Stream.on = on;
            case "multidraw" -> MultiDraw.on = on;
            default -> throw new IllegalArgumentException("nothing to compare called " + what);
        }
    }

    // what Honeydusk keeps of the cloud shadows, read for comparing two builds
    static void dumpClouds() {
        try {
            var type = Class.forName("honeydusk.visuals.CloudShadows");
            StringBuilder line = new StringBuilder("HONEYDUSK CLOUDS");
            for (String name : new String[] {"mapX", "mapZ", "foot", "width", "height"}) {
                var field = type.getDeclaredField(name);
                field.setAccessible(true);
                line.append(' ').append(name).append('=').append(field.get(null));
            }
            var game = net.minecraft.client.Minecraft.getInstance();
            line.append(" camera=").append(game.player.position()).append(" gameTime=").append(game.level.getGameTime()).append(" dayTime=").append(game.level.getDayTime());
            System.out.println(line);
        } catch (ReflectiveOperationException missing) {
            System.out.println("HONEYDUSK CLOUDS unreadable " + missing);
        }
    }
}
