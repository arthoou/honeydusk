package honeydusk.photo;

import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;

// the player's own figure in the picture, in a pose only this client sees
public final class PhotoFigure {
    static final int AS_IS = 0, HIDDEN = 1, WAVE = 2, CHEER = 3, SIT = 4, STRIDE = 5, POINT = 6, BOW = 7;

    // turns in radians: right arm, left arm, right leg, left leg, body, each around x, y and z, then how far the figure sits down in blocks
    private static final float[][] POSES = {
            null, null,
            {-0.15f, 0.0f, 2.45f, 0.12f, 0.0f, -0.12f, 0.0f, 0.0f, 0.05f, 0.0f, 0.0f, -0.05f, 0.0f, 0.0f, 0.0f, 0.0f},
            {-0.2f, 0.0f, 2.65f, -0.2f, 0.0f, -2.65f, 0.0f, 0.0f, 0.12f, 0.0f, 0.0f, -0.12f, 0.0f, 0.0f, 0.0f, 0.0f},
            {-0.55f, 0.25f, 0.05f, -0.55f, -0.25f, -0.05f, -1.5f, 0.22f, 0.05f, -1.5f, -0.22f, -0.05f, 0.0f, 0.0f, 0.0f, 0.62f},
            {0.7f, 0.0f, 0.06f, -0.7f, 0.0f, -0.06f, -0.6f, 0.0f, 0.0f, 0.6f, 0.0f, 0.0f, 0.0f, 0.0f, 0.0f, 0.03f},
            {-1.62f, -0.1f, 0.0f, 0.1f, 0.0f, -0.1f, 0.0f, 0.0f, 0.04f, 0.0f, 0.0f, -0.04f, 0.0f, 0.0f, 0.0f, 0.0f},
            {-0.9f, -0.75f, 0.0f, 0.55f, 0.0f, -0.2f, 0.0f, 0.0f, 0.03f, 0.0f, 0.0f, -0.03f, 0.55f, 0.0f, 0.0f, 0.0f}};

    private static final float[] now = new float[16];
    private static float posed, faced, age;

    private PhotoFigure() {}

    static void advance(float seconds) {
        age += seconds;
        float[] goal = PhotoMode.open() ? POSES[PhotoLook.POSE.value()] : null;
        float share = 1.0f - (float) Math.exp(-seconds * 10.0f);
        if (goal != null) {
            // from rest the figure moves straight into the pose, from one pose to the next it passes between them
            for (int part = 0; part < now.length; part++) now[part] = posed < 0.02f ? goal[part] : now[part] + (goal[part] - now[part]) * share;
        }
        posed += ((goal != null ? 1.0f : 0.0f) - posed) * share;
        faced += ((PhotoMode.open() && PhotoLook.FACING.on() ? 1.0f : 0.0f) - faced) * share;
    }

    private static boolean own(int id) {
        var player = Minecraft.getInstance().player;
        return PhotoMode.on() && player != null && player.getId() == id;
    }

    // the player as it stood before the picture turned it, put back once it is drawn
    private static float keptBody, keptBodyBefore, keptHead, keptHeadBefore, keptPitch, keptPitchBefore;
    private static boolean turned;

    // as the player is drawn: it sits down into its pose and turns to the camera for this drawing only
    public static void place(net.minecraft.world.entity.LivingEntity player, float partialTick, com.mojang.blaze3d.vertex.PoseStack pose) {
        if (!own(player.getId())) return;
        if (posed > 0.002f) pose.translate(0.0f, -now[15] * posed * player.getScale(), 0.0f);
        if (faced < 0.002f) return;
        var spot = PhotoMode.camera().place();
        var at = player.getPosition(partialTick);
        double across = spot.x - at.x, along = spot.z - at.z, up = spot.y - (at.y + player.getEyeHeight());
        float bodyRot = Mth.rotLerp(partialTick, player.yBodyRotO, player.yBodyRot), headRot = Mth.rotLerp(partialTick, player.yHeadRotO, player.yHeadRot);
        float yRot = Mth.wrapDegrees(headRot - bodyRot), xRot = Mth.lerp(partialTick, player.xRotO, player.getXRot());
        float toward = (float) Math.toDegrees(Math.atan2(-across, along)), seen = bodyRot + yRot;
        float turn = Mth.wrapDegrees(toward - seen) * faced;
        // the head leads and the body follows for what is left
        float head = net.minecraft.util.Mth.clamp(Mth.wrapDegrees(seen + turn - bodyRot), -28.0f, 28.0f);
        float body = seen + turn - head;
        float tilt = net.minecraft.util.Mth.clamp((float) -Math.toDegrees(Math.atan2(up, Math.hypot(across, along))), -50.0f, 50.0f);
        xRot += (tilt - xRot) * faced;
        keptBody = player.yBodyRot;
        keptBodyBefore = player.yBodyRotO;
        keptHead = player.yHeadRot;
        keptHeadBefore = player.yHeadRotO;
        keptPitch = player.getXRot();
        keptPitchBefore = player.xRotO;
        player.yBodyRot = player.yBodyRotO = body;
        player.yHeadRot = player.yHeadRotO = body + head;
        player.setXRot(xRot);
        player.xRotO = xRot;
        turned = true;
    }

    public static void placed(net.minecraft.world.entity.LivingEntity player) {
        if (!turned) return;
        turned = false;
        player.yBodyRot = keptBody;
        player.yBodyRotO = keptBodyBefore;
        player.yHeadRot = keptHead;
        player.yHeadRotO = keptHeadBefore;
        player.setXRot(keptPitch);
        player.xRotO = keptPitchBefore;
    }

    public static void pose(HumanoidModel<?> model, int id) {
        if (posed < 0.002f || !own(id)) return;
        turn(model.rightArm, 0);
        turn(model.leftArm, 3);
        turn(model.rightLeg, 6);
        turn(model.leftLeg, 9);
        int pose = PhotoLook.POSE.value();
        if (pose == WAVE) model.rightArm.zRot += Mth.sin(age * 5.5f) * 0.22f * posed;
        if (now[12] != 0.0f) {
            // a bow bends at the hips, so what hangs from the shoulders comes along
            float bend = now[12] * posed, down = 12.0f * (1.0f - Mth.cos(bend)), ahead = -12.0f * Mth.sin(bend);
            model.body.xRot = bend;
            for (var part : new ModelPart[] {model.body, model.head, model.rightArm, model.leftArm}) {
                part.y += down;
                part.z += ahead;
            }
            model.head.xRot += bend * 0.7f;
        }
    }

    private static void turn(ModelPart part, int from) {
        part.xRot += (now[from] - part.xRot) * posed;
        part.yRot += (now[from + 1] - part.yRot) * posed;
        part.zRot += (now[from + 2] - part.zRot) * posed;
    }
}
