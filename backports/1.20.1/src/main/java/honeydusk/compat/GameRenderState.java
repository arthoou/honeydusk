package honeydusk.compat;

import honeydusk.compat.state.CameraRenderState;
import honeydusk.compat.state.FogData;
import honeydusk.compat.state.SkyRenderState;
import java.util.IdentityHashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.world.level.material.FogType;
import org.joml.Matrix4f;
import org.joml.Vector4f;

// What the game of 26.1 keeps of the frame being drawn and 1.21.11 hands around in arguments: the fog, the medium the camera
// is in, the projection and the turn of the view. It is filled as the level is drawn.
public final class GameRenderState {
    public static final class Camera extends CameraRenderState {
        public FogType fogType = FogType.NONE;
        public FogData fogData;
        public Matrix4f projectionMatrix = new Matrix4f();
        public Matrix4f viewRotationMatrix = new Matrix4f();
    }

    public static final class Level {
        public final Camera cameraRenderState = new Camera();
        public SkyRenderState skyRenderState = new SkyRenderState();
        public float cloudHeight;
    }

    private static final GameRenderState STATE = new GameRenderState();
    // the colour of each fog as it was worked out
    private static final Map<FogData, Vector4f> COLORS = new IdentityHashMap<>();

    public final Level levelRenderState = new Level();

    private GameRenderState() {}

    public static GameRenderState get() { return STATE; }

    public static Vector4f color(FogData fog) { return fog == null ? null : COLORS.get(fog); }

    public static void fog(FogData fog, Vector4f color) {
        COLORS.clear();
        COLORS.put(fog, new Vector4f(color));
        STATE.levelRenderState.cameraRenderState.fogData = fog;
    }

    // as the level begins to be drawn: 1.21.1 hands these around in arguments, here they are kept as 1.21.9 keeps them
    public static void frame(net.minecraft.client.Camera camera, Matrix4f view, Matrix4f projection, float partialTick) {
        var game = Minecraft.getInstance();
        var level = STATE.levelRenderState;
        var state = level.cameraRenderState;
        state.pos = camera.getPosition();
        state.blockPos = camera.getBlockPosition();
        state.entityPos = camera.getEntity() == null ? state.pos : camera.getEntity().getPosition(partialTick);
        state.orientation = new org.joml.Quaternionf(camera.rotation());
        state.initialized = camera.isInitialized();
        state.fogType = camera.getFluidInCamera();
        state.projectionMatrix.set(projection);
        state.viewRotationMatrix.set(view);
        var world = game.level;
        level.cloudHeight = world == null ? 0.0f : world.effects().getCloudHeight();
        sky(level.skyRenderState, world, camera, partialTick);
    }

    // the sky of 1.21.1 put into the shape of 1.21.9's: the sun turns with the time of day from noon, the moon faces it
    private static void sky(SkyRenderState sky, net.minecraft.client.multiplayer.ClientLevel world, net.minecraft.client.Camera camera, float partialTick) {
        if (world == null) {
            sky.skybox = SkyRenderState.Skybox.NONE;
            return;
        }
        sky.skybox = switch (world.effects().skyType()) {
            case NORMAL -> SkyRenderState.Skybox.OVERWORLD;
            case END -> SkyRenderState.Skybox.END;
            default -> SkyRenderState.Skybox.NONE;
        };
        if (sky.skybox != SkyRenderState.Skybox.OVERWORLD) return;
        float time = world.getTimeOfDay(partialTick);
        sky.sunAngle = time * (float) (Math.PI * 2.0);
        sky.moonAngle = sky.sunAngle + (float) Math.PI;
        sky.starAngle = sky.sunAngle;
        sky.rainBrightness = 1.0f - world.getRainLevel(partialTick);
        sky.starBrightness = world.getStarBrightness(partialTick);
        float[] dawn = world.effects().getSunriseColor(time, partialTick);
        sky.sunriseAndSunsetColor = dawn == null ? 0 : ARGB.colorFromFloat(dawn[3], dawn[0], dawn[1], dawn[2]);
        sky.moonPhase = SkyRenderState.MoonPhase.values()[world.getMoonPhase()];
        var color = world.getSkyColor(camera.getPosition(), partialTick);
        sky.skyColor = ARGB.colorFromFloat(1.0f, (float) color.x, (float) color.y, (float) color.z);
        var player = Minecraft.getInstance().player;
        sky.shouldRenderDarkDisc = player != null && player.getEyePosition(partialTick).y - world.getLevelData().getHorizonHeight(world) < 0.0;
    }
}
