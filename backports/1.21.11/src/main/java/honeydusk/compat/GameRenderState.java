package honeydusk.compat;

import java.util.IdentityHashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.fog.FogData;
import net.minecraft.client.renderer.state.CameraRenderState;
import net.minecraft.client.renderer.state.SkyRenderState;
import net.minecraft.world.attribute.EnvironmentAttributes;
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

    // as the level begins to be drawn
    public static void frame(net.minecraft.client.Camera camera, Matrix4f view, Matrix4f projection) {
        var game = Minecraft.getInstance();
        var level = STATE.levelRenderState;
        var state = level.cameraRenderState;
        var vanilla = game.gameRenderer.getLevelRenderState();
        if (vanilla != null) {
            level.skyRenderState = vanilla.skyRenderState;
            var from = vanilla.cameraRenderState;
            if (from != null) {
                state.initialized = from.initialized;
                state.entityPos = from.entityPos;
                state.orientation = from.orientation;
            }
        }
        state.pos = camera.position();
        state.blockPos = camera.blockPosition();
        if (state.orientation == null) state.orientation = new org.joml.Quaternionf(camera.rotation());
        state.initialized = true;
        state.fogType = camera.getFluidInCamera();
        state.projectionMatrix.set(projection);
        state.viewRotationMatrix.set(view);
        level.cloudHeight = game.level == null ? 0.0f : camera.attributeProbe().getValue(EnvironmentAttributes.CLOUD_HEIGHT, 1.0f);
    }
}
