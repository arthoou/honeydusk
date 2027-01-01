package honeydusk.visuals;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.util.Mth;
import honeydusk.HoneyduskOptions;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import org.joml.Quaternionf;

// a cape cut into strips that hang one from another, each following the strip above it a little late, so it bends and ripples
public final class FlowingCape {
    // one strip to each row of the cape's picture
    private static final int STRIPS = 16;
    // how tall a strip is where another follows: it reaches under that one, so a bend shows no gap
    private static final float REACH = 1.1f;
    private static final float DEGREE = (float) (Math.PI / 180.0);
    // how hard a strip is drawn into the line of the one above it, how fast its swing dies, how much a lower strip sags towards hanging
    private static final float STIFF = 260.0f, DAMP = 17.0f, SAG = 30.0f;
    // the ripple of a cape in the wind of running: how strong at the hem, how fast it runs down
    private static final float FLUTTER = 900.0f, RUN = 11.0f;

    // the strips of a cape, one hanging from the other: each turns about the middle of its thickness, so a bend opens no gap
    private static final class Strips {
        final ModelPart[] strips = new ModelPart[STRIPS];
        final ModelPart root;

        Strips(ModelPart root) {
            this.root = root;
            var part = root.getChild("cape");
            strips[0] = part;
            for (int strip = 1; strip < STRIPS; strip++) strips[strip] = part = part.getChild("strip");
        }
    }

    private static final class Cloth {
        final float[] angle = new float[STRIPS], speed = new float[STRIPS];
        float age = Float.NaN, time;
        long seen;
    }

    private static final Map<Integer, Cloth> CLOTHS = new HashMap<>();
    private static Strips figure;
    private static long swept;

    private FlowingCape() {}

    public static boolean on() { return HoneyduskOptions.flowingCape(); }

    private static Strips strips() {
        if (figure == null) figure = new Strips(build().bakeRoot());
        return figure;
    }

    private static LayerDefinition build() {
        var mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        // where the game's cape piece lies once its layer has turned it, one strip to each row of the picture
        PartDefinition part = root.addOrReplaceChild("cape", CubeListBuilder.create().texOffs(0, 0).addBox(-5.0f, 0.0f, -0.5f, 10.0f, REACH, 1.0f),
                PartPose.offset(0.0f, 0.0f, -0.5f));
        for (int strip = 1; strip < STRIPS; strip++) {
            part = part.addOrReplaceChild("strip", CubeListBuilder.create().texOffs(0, strip).addBox(-5.0f, 0.0f, -0.5f, 10.0f, strip < STRIPS - 1 ? REACH : 1.0f, 1.0f), PartPose.offset(0.0f, 1.0f, 0.0f));
        }
        return LayerDefinition.create(mesh, 64, 32);
    }

    // how far the game's cape layer leans the cape back, in degrees, and how far it flaps, as it works them out
    private static float[] lean(AbstractClientPlayer player, float partialTick) {
        double x = Mth.lerp(partialTick, player.xCloakO, player.xCloak) - Mth.lerp(partialTick, player.xo, player.getX());
        double y = Mth.lerp(partialTick, player.yCloakO, player.yCloak) - Mth.lerp(partialTick, player.yo, player.getY());
        double z = Mth.lerp(partialTick, player.zCloakO, player.zCloak) - Mth.lerp(partialTick, player.zo, player.getZ());
        float body = Mth.rotLerp(partialTick, player.yBodyRotO, player.yBodyRot);
        double sin = Mth.sin(body * DEGREE), cos = -Mth.cos(body * DEGREE);
        float flap = Mth.clamp((float) y * 10.0f, -6.0f, 32.0f);
        float back = Mth.clamp((float) (x * sin + z * cos) * 100.0f, 0.0f, 150.0f);
        flap += Mth.sin(Mth.lerp(partialTick, player.walkDistO, player.walkDist) * 6.0f) * 32.0f * Mth.lerp(partialTick, player.oBob, player.bob);
        if (player.isCrouching()) flap += 25.0f;
        return new float[] {back, flap};
    }

    // in place of the game's single cape piece, drawn where its layer put it: the strips, each turned after the one above it
    public static void draw(PoseStack pose, VertexConsumer buffer, int light, int overlay, AbstractClientPlayer player, float partialTick) {
        float[] lean = lean(player, partialTick);
        var cloth = cloth(player.getId(), lean[0], lean[1], player.tickCount + partialTick);
        var parts = strips();
        for (int strip = 1; strip < STRIPS; strip++) parts.strips[strip].xRot = -(cloth.angle[strip] - cloth.angle[strip - 1]) * DEGREE;
        parts.root.render(pose, buffer, light, overlay);
    }

    private static Cloth cloth(int id, float capeLean, float capeFlap, float ageInTicks) {
        long now = System.currentTimeMillis();
        if (now - swept > 5000L) {
            // capes not drawn for a while are let go
            swept = now;
            CLOTHS.values().removeIf(each -> now - each.seen > 5000L);
        }
        var cloth = CLOTHS.computeIfAbsent(id, each -> new Cloth());
        cloth.seen = now;
        float top = 6.0f + capeLean / 2.0f + capeFlap, rushing = Math.max(0.0f, Math.min(1.0f, capeLean / 50.0f));
        float passed = (ageInTicks - cloth.age) / 20.0f;
        // posed again in the same moment, for its shadow or in a world at rest, the cape hangs as it did
        if (Math.abs(passed) < 1.0e-5f) return cloth;
        cloth.age = ageInTicks;
        if (!(passed > 0.0f) || passed > 0.25f) {
            // a cape just come into sight, or after a long gap, hangs straight as the game would hang it
            java.util.Arrays.fill(cloth.angle, top);
            java.util.Arrays.fill(cloth.speed, 0.0f);
            return cloth;
        }
        for (float left = passed; left > 0.0f; left -= 0.004f) {
            float step = Math.min(left, 0.004f);
            cloth.time += step;
            cloth.angle[0] = top;
            for (int strip = 1; strip < STRIPS; strip++) {
                float down = strip / (float) (STRIPS - 1);
                float pull = (cloth.angle[strip - 1] - cloth.angle[strip]) * STIFF - cloth.angle[strip] * SAG * down;
                float flutter = rushing * FLUTTER * HoneyduskOptions.capeStrength() * down * down * (float) Math.sin(cloth.time * RUN - strip * 0.55f);
                cloth.speed[strip] += (pull + flutter - cloth.speed[strip] * DAMP) * step;
                cloth.angle[strip] += cloth.speed[strip] * step;
            }
        }
        return cloth;
    }
}
