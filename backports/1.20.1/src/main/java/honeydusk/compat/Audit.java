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
        makeWorld();
        titleShots();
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
                // a measuring run on the real graphics card keeps its window out of the way
                if (Boolean.getBoolean("honeydusk.shot.hidden")) {
                    var window = game.getWindow();
                    game.execute(() -> org.lwjgl.glfw.GLFW.glfwHideWindow(window.getWindow()));
                }
                long time = Long.getLong("honeydusk.shot.time", -1L);
                var server = game.getSingleplayerServer();
                if (time >= 0L && server != null) server.execute(() -> {
                    for (var level : server.getAllLevels()) level.setDayTime(time);
                });
                // the same commands the compare helper of the original runs, so both stand in the same place and weather
                // "wait <seconds>" stops between them (a place must load before it is built on), "shot <name>" takes a picture there
                String commands = System.getProperty("honeydusk.shot.commands", "");
                var taker = game;
                if (server != null && !commands.isBlank()) {
                    for (String each : commands.split(";")) {
                        String command = each.strip();
                        if (command.startsWith("wait ")) Thread.sleep((long) (Double.parseDouble(command.substring(5).strip()) * 1000.0));
                        else if (command.startsWith("shot ")) {
                            String name = command.substring(5).strip() + ".png";
                            dumpClouds();
                            taker.execute(() -> Screenshot.grab(taker.gameDirectory, name, taker.getMainRenderTarget(),
                                    text -> System.out.println("HONEYDUSK SHOT " + text.getString())));
                        } else if (command.equals("open")) {
                            taker.execute(() -> taker.setScreen(new honeydusk.gui.SettingsScreen(null)));
                        } else if (command.equals("state")) {
                            taker.execute(() -> System.out.println("HONEYDUSK STATE screen=" + (taker.screen == null ? "none" : taker.screen.getClass().getSimpleName())
                                    + " level=" + (taker.level != null) + " player=" + (taker.player != null) + " fps=" + taker.getFps() + " renderDistance=" + taker.options.renderDistance().get()
                                    + (taker.player == null ? "" : " at=" + taker.player.position() + " camera=" + taker.gameRenderer.getMainCamera().getPosition())));
                        } else if (command.equals("view")) {
                            // the camera's perspective changed as the key for it does (F5)
                            taker.execute(() -> {
                                var was = taker.options.getCameraType();
                                taker.options.setCameraType(was.cycle());
                                if (was.isFirstPerson() != taker.options.getCameraType().isFirstPerson())
                                    taker.gameRenderer.checkEntityPostEffect(taker.options.getCameraType().isFirstPerson() ? taker.getCameraEntity() : null);
                                taker.levelRenderer.needsUpdate();
                            });
                        } else if (command.equals("close")) {
                            taker.execute(() -> taker.setScreen(null));
                        } else if (command.startsWith("click ") || command.startsWith("drag ") || command.startsWith("scroll ") || command.startsWith("key ")) {
                            // the pointer and keys as the player uses them, in the interface's own units
                            String[] by = command.split(" ");
                            taker.execute(() -> {
                                var screen = taker.screen;
                                if (screen == null) return;
                                System.out.println("HONEYDUSK GUI " + command + " on " + screen.getClass().getSimpleName());
                                switch (by[0]) {
                                    case "click" -> {
                                        double x = Double.parseDouble(by[1]), y = Double.parseDouble(by[2]);
                                        screen.mouseMoved(x, y);
                                        screen.mouseClicked(x, y, 0);
                                        screen.mouseReleased(x, y, 0);
                                    }
                                    case "drag" -> {
                                        double x = Double.parseDouble(by[1]), y = Double.parseDouble(by[2]), toX = Double.parseDouble(by[3]), toY = Double.parseDouble(by[4]);
                                        screen.mouseMoved(x, y);
                                        screen.mouseClicked(x, y, 0);
                                        for (int step = 1; step <= 8; step++) {
                                            double atX = x + (toX - x) * step / 8.0, atY = y + (toY - y) * step / 8.0;
                                            screen.mouseMoved(atX, atY);
                                            screen.mouseDragged(atX, atY, 0, (toX - x) / 8.0, (toY - y) / 8.0);
                                        }
                                        screen.mouseReleased(toX, toY, 0);
                                    }
                                    case "scroll" -> screen.mouseScrolled(Double.parseDouble(by[1]), Double.parseDouble(by[2]), Double.parseDouble(by[3]));
                                    default -> {
                                        int key = Integer.parseInt(by[1]);
                                        screen.keyPressed(key, 0, 0);
                                        screen.keyReleased(key, 0, 0);
                                    }
                                }
                            });
                        } else if (command.startsWith("player ")) {
                            // the camera moved by the client itself, a step at a time, as walking does
                            String[] by = command.substring(7).strip().split(" ");
                            taker.execute(() -> {
                                var player = taker.player;
                                if (player != null) player.setPos(player.getX() + Double.parseDouble(by[0]), player.getY() + Double.parseDouble(by[1]), player.getZ() + Double.parseDouble(by[2]));
                            });
                        } else server.execute(() -> server.getCommands().performPrefixedCommand(server.createCommandSourceStack(), command));
                    }
                }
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
                    found.execute(() -> Screenshot.grab(found.gameDirectory, name, found.getMainRenderTarget(),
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

    // -Dhoneydusk.shot.title=<shots> saves the title screen that many times, four seconds apart, and closes
    private static void titleShots() {
        int shots = Integer.getInteger("honeydusk.shot.title", 0);
        if (shots <= 0) return;
        var watcher = new Thread(() -> {
            try {
                Minecraft game;
                while ((game = Minecraft.getInstance()) == null || game.getOverlay() != null
                        || !(game.screen instanceof net.minecraft.client.gui.screens.TitleScreen)) Thread.sleep(500);
                var found = game;
                for (int shot = 1; shot <= shots; shot++) {
                    Thread.sleep(4000L);
                    String name = "honeydusk-title-" + shot + ".png";
                    found.execute(() -> net.minecraft.client.Screenshot.grab(found.gameDirectory, name, found.getMainRenderTarget(),
                            text -> System.out.println("HONEYDUSK SHOT " + text.getString())));
                }
                Thread.sleep(2000L);
                found.execute(found::stop);
            } catch (InterruptedException ignored) {
            }
        }, "Honeydusk title shots");
        watcher.setDaemon(true);
        watcher.start();
    }

    // -Dhoneydusk.shot.make=<name>:<seed> makes that world from the title screen, when the port has no world of its version yet
    private static void makeWorld() {
        String asked = System.getProperty("honeydusk.shot.make", "");
        if (!asked.contains(":")) return;
        String name = asked.substring(0, asked.indexOf(':'));
        long seed = Long.parseLong(asked.substring(asked.indexOf(':') + 1));
        var maker = new Thread(() -> {
            try {
                Minecraft game;
                while ((game = Minecraft.getInstance()) == null || game.getOverlay() != null
                        || !(game.screen instanceof net.minecraft.client.gui.screens.TitleScreen)) Thread.sleep(500);
                var found = game;
                found.execute(() -> {
                    var rules = new net.minecraft.world.level.GameRules();
                    var settings = new net.minecraft.world.level.LevelSettings(name, net.minecraft.world.level.GameType.CREATIVE, false,
                            net.minecraft.world.Difficulty.PEACEFUL, true, rules, net.minecraft.world.level.WorldDataConfiguration.DEFAULT);
                    found.createWorldOpenFlows().createFreshLevel(name, settings, new net.minecraft.world.level.levelgen.WorldOptions(seed, true, false),
                            net.minecraft.world.level.levelgen.presets.WorldPresets::createNormalWorldDimensions);
                });
            } catch (InterruptedException ignored) {
            }
        }, "Honeydusk world");
        maker.setDaemon(true);
        maker.start();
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
            case "multidraw" -> honeydusk.gpu.MultiDraw.on = on;
            case "stream" -> honeydusk.compat.Stream.on = on;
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
