package honeydusk.visuals;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import honeydusk.HoneyduskOptions;
import honeydusk.compat.Quads;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.AABB;
import org.joml.Vector3f;

// a dropped item that comes to the ground hops twice, stops turning and lies down: a flat one on its face, a block on its base
public final class RestingItems {
    // the tick the item touched the ground, kept on the item while it stays there
    public interface Ground {
        int honeydusk$landed();

        void honeydusk$landed(int tick);
    }

    // how many ticks an item takes to lie down, and the two hops it does so in, each with its length and height
    private static final float SETTLE = 14.0f, FIRST = 6.0f, SECOND = 4.0f, HIGH = 0.17f, LOW = 0.05f;
    // an item that lay there before it came into sight touches the ground within so many ticks, and lies at once
    private static final int LAY = 3;
    // the item being drawn, set as its drawing begins, with its age this frame, the tick it landed on and its model's bounds
    private static ItemEntity drawn;
    private static float age, landed, spacing;
    private static AABB box;
    // the bounds of each model as the ground shows it, worked out once a model
    private static final Map<BakedModel, AABB> BOXES = new WeakHashMap<>();

    private RestingItems() {}

    public static boolean on() { return HoneyduskOptions.restingItems(); }

    public static void tick(ItemEntity item, Ground ground) {
        if (!item.onGround()) ground.honeydusk$landed(-1);
        else if (ground.honeydusk$landed() < 0) {
            ground.honeydusk$landed(item.tickCount);
            if (on() && item.tickCount > LAY) Crumbs.landed(item);
        }
    }

    public static void drawing(ItemEntity item, float partial, ItemStack stack, BakedModel model) {
        drawn = item;
        age = item.tickCount + partial;
        int tick = ((Ground) item).honeydusk$landed();
        landed = tick < 0 ? -1.0f : tick;
        box = on() && tick >= 0 ? bounds(stack, model) : null;
        spacing = 0.09375f * model.getTransforms().ground.scale.z();
    }

    // 1.21.1 keeps no bounds for an item's model, so they are measured from its faces as the ground turns and sizes them
    private static AABB bounds(ItemStack stack, BakedModel model) {
        if (stack.is(Items.TRIDENT) || stack.is(Items.SPYGLASS)) {
            var id = ModelResourceLocation.inventory(ResourceLocation.withDefaultNamespace(stack.is(Items.TRIDENT) ? "trident" : "spyglass"));
            model = Minecraft.getInstance().getModelManager().getModel(id);
        }
        return BOXES.computeIfAbsent(model, RestingItems::measure);
    }

    private static AABB measure(BakedModel model) {
        var pose = new PoseStack();
        model.getTransforms().getTransform(ItemDisplayContext.GROUND).apply(false, pose);
        pose.translate(-0.5f, -0.5f, -0.5f);
        var matrix = pose.last().pose();
        var random = RandomSource.create(42L);
        float[] most = {Float.MAX_VALUE, Float.MAX_VALUE, Float.MAX_VALUE, -Float.MAX_VALUE, -Float.MAX_VALUE, -Float.MAX_VALUE};
        var corner = new Vector3f();
        boolean any = false;
        for (int side = 0; side <= 6; side++) {
            random.setSeed(42L);
            for (var quad : model.getQuads(null, side < 6 ? Direction.values()[side] : null, random)) {
                for (int at = 0; at < 4; at++) {
                    any = true;
                    matrix.transformPosition(Quads.position(quad, at), corner);
                    take(most, corner);
                }
            }
        }
        // a model drawn by a renderer of its own, as a chest is, fills its block
        if (!any) for (int at = 0; at < 8; at++) take(most, matrix.transformPosition(at & 1, at >> 1 & 1, at >> 2 & 1, corner));
        return new AABB(most[0], most[1], most[2], most[3], most[4], most[5]);
    }

    private static void take(float[] most, Vector3f corner) {
        most[0] = Math.min(most[0], corner.x);
        most[1] = Math.min(most[1], corner.y);
        most[2] = Math.min(most[2], corner.z);
        most[3] = Math.max(most[3], corner.x);
        most[4] = Math.max(most[4], corner.y);
        most[5] = Math.max(most[5], corner.z);
    }

    private static int shown(int count) { return count <= 1 ? 1 : count <= 16 ? 2 : count <= 32 ? 3 : count <= 48 ? 4 : 5; }

    // the ticks since it touched the ground, below nothing while it is in the air
    private static float lain() {
        if (!on() || drawn == null || box == null || landed < 0.0f) return -1.0f;
        return landed <= LAY ? SETTLE : Math.clamp(age - landed, 0.0f, SETTLE);
    }

    private static float hop(float lain) {
        float second = lain - FIRST;
        if (second < 0.0f) return HIGH * 4.0f * lain / FIRST * (1.0f - lain / FIRST);
        return second < SECOND ? LOW * 4.0f * second / SECOND * (1.0f - second / SECOND) : 0.0f;
    }

    // a swing about the place it comes to rest in, dying away
    private static float swing(float lain) { return lain >= SETTLE ? 0.0f : (float) Math.exp(-lain * 0.28f) * Mth.cos(lain * 0.6f) * (1.0f - lain / SETTLE); }

    private static boolean flat() { return box.getZsize() <= 0.0625; }

    // the lift the game gives a dropped item, bobbing, eased down to where the item rests on the ground
    public static void lift(PoseStack pose, float x, float y, float z) {
        float lain = lain();
        if (lain < 0.0f) {
            pose.translate(x, y, z);
            return;
        }
        // 1.21.1 bobs an item by its own age, which counts along with its ticks
        float ageLanded = drawn.getAge() - (drawn.tickCount - landed);
        float bob = Mth.sin((age - drawn.tickCount + drawn.getAge()) / 10.0f + drawn.bobOffs) * 0.1f + 0.1f;
        float bobLanded = Mth.sin(ageLanded / 10.0f + drawn.bobOffs) * 0.1f + 0.1f;
        float from = y - bob + bobLanded, rest;
        if (flat()) {
            // a pile of flat items lies as a stack, its lowest one on the ground, as far apart as 1.21.1 lays them
            rest = spacing * Math.max(0, shown(drawn.getItem().getCount()) - 1) / 2.0f + (float) box.getZsize() / 2.0f + 0.004f;
        } else {
            rest = (float) -box.minY;
        }
        // it drops the rest of the way at once, and hops from there
        float left = Math.max(0.0f, 1.0f - lain / 3.0f);
        pose.translate(x, rest + (from - rest) * left * left + hop(lain), z);
    }

    // a resting item keeps the turn it had as it landed and is laid down, in place of the game's turn
    public static boolean rest(PoseStack pose) {
        float lain = lain();
        if (lain < 0.0f) return false;
        // the first hop turns it a little further round
        float round = Math.min(1.0f, lain / (FIRST + SECOND)), spin = (drawn.getAge() - (drawn.tickCount - landed)) / 20.0f + drawn.bobOffs + 0.7f * round * (2.0f - round);
        pose.mulPose(Axis.YP.rotation(spin));
        // a flat one tips over and rocks until it lies, a block only rocks
        float tip = flat() ? -Mth.HALF_PI * (1.0f - swing(lain)) : 0.35f * swing(lain) * Math.min(1.0f, lain * 0.5f);
        if (tip != 0.0f) pose.mulPose(Axis.XP.rotation(tip));
        return true;
    }
}
