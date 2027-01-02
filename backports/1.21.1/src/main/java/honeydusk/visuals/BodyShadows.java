package honeydusk.visuals;

import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.Model;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.multiplayer.ClientLevel;
import honeydusk.compat.state.CameraRenderState;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.item.PrimedTnt;
import net.minecraft.world.entity.vehicle.VehicleEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.AbstractBannerBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.SignBlock;
import net.minecraft.world.level.block.piston.MovingPistonBlock;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;
import honeydusk.Honeydusk;
import honeydusk.render.Draw;
import honeydusk.render.SunCast;

// what moves under the sun: creatures, vehicles and dropped things throw their own shapes, and stand in the shade of the land
public final class BodyShadows {
    // blocks from the camera within which a body throws its shape, and where that begins to give way to the game's round shadow
    static final float REACH = 26.0f, FULL = 19.0f;
    private static final int MOST = 48, MOST_BLOCKS = 96;
    private static final long BLOCKS_NANOS = 400_000_000L, LOOK_NANOS = 120_000_000L, BLOCK_LOOK_NANOS = 500_000_000L;
    // how far toward the light a creature looks for what shades it
    private static final double SIGHT = 56.0;

    // how much of the light reaches a creature or a block
    private static final class Stand {
        float lit = 1.0f, target = 1.0f;
        long looked, eased;

        float eased(long now) {
            float step = eased == 0L ? 1.0f : Math.min(1.0f, (now - eased) / 1.0e9f) * 5.0f;
            eased = now;
            lit += Math.clamp(target - lit, -step, step);
            return lit;
        }
    }

    private static final ByteBufferBuilder BYTES = new ByteBufferBuilder(1 << 18);
    private static final List<Entity> BODIES = new ArrayList<>();
    private static final List<AABB> BLOCKS = new ArrayList<>();
    private static final Set<EntityType<?>> BROKEN = new HashSet<>();
    private static final Int2ObjectOpenHashMap<Stand> STANDS = new Int2ObjectOpenHashMap<>();
    private static final Long2ObjectOpenHashMap<Stand> BLOCK_STANDS = new Long2ObjectOpenHashMap<>();
    private static final PoseStack POSE = new PoseStack();
    private static final Vector3f CORNER = new Vector3f();
    // takes the shapes a creature's renderer hands in and drops everything else
    // the places of what a creature is drawn of, into the map of the sun; its shadow, name, sheens and lines are left out
    private static final VertexConsumer PLACES = new VertexConsumer() {
        @Override public VertexConsumer addVertex(float x, float y, float z) { into.addVertex(x, y, z); return this; }

        @Override public VertexConsumer setColor(int red, int green, int blue, int alpha) { return this; }

        @Override public VertexConsumer setUv(float u, float v) { return this; }

        @Override public VertexConsumer setUv1(int u, int v) { return this; }

        @Override public VertexConsumer setUv2(int u, int v) { return this; }

        @Override public VertexConsumer setNormal(float x, float y, float z) { return this; }
    };
    public static final VertexConsumer NOTHING = new VertexConsumer() {
        @Override public VertexConsumer addVertex(float x, float y, float z) { return this; }

        @Override public VertexConsumer setColor(int red, int green, int blue, int alpha) { return this; }

        @Override public VertexConsumer setUv(float u, float v) { return this; }

        @Override public VertexConsumer setUv1(int u, int v) { return this; }

        @Override public VertexConsumer setUv2(int u, int v) { return this; }

        @Override public VertexConsumer setNormal(float x, float y, float z) { return this; }
    };
    private static final net.minecraft.client.renderer.MultiBufferSource SHAPES = type -> {
        String name = honeydusk.compat.RenderTypes.name(type);
        return name.startsWith("text") || name.contains("shadow") || name.contains("glint") || name.contains("leash") || name.contains("lines")
                || type.mode() != com.mojang.blaze3d.vertex.VertexFormat.Mode.QUADS ? NOTHING : PLACES;
    };
    private static BufferBuilder into;
    private static long blocksAt;
    // how much of the light reaches the creature being readied for drawing
    private static float lit = 1.0f;

    private BodyShadows() {}

    static void forget() {
        BODIES.clear();
        BLOCKS.clear();
        STANDS.clear();
        BLOCK_STANDS.clear();
        blocksAt = 0L;
    }

    static void draw(ClientLevel level, CameraRenderState camera) {
        var game = Minecraft.getInstance();
        var eye = camera.pos;
        gather(level, eye);
        into = Draw.builder(BYTES, DefaultVertexFormat.POSITION, true);
        var ticks = level.tickRateManager();
        var dispatcher = game.getEntityRenderDispatcher();
        for (var body : BODIES) {
            float partial = game.getTimer().getGameTimeDeltaPartialTick(!ticks.isEntityFrozen(body));
            if (body instanceof FallingBlockEntity || body instanceof PrimedTnt) {
                box(body.getBoundingBox().move(body.getPosition(partial).subtract(body.position())), eye);
                continue;
            }
            POSE.pushPose();
            honeydusk.compat.Unseen.begin();
            try {
                // the creature as the game draws it this frame, round the eye
                var at = body.getPosition(partial);
                dispatcher.render(body, at.x - eye.x, at.y - eye.y, at.z - eye.z, net.minecraft.util.Mth.lerp(partial, body.yRotO, body.getYRot()), partial, POSE, SHAPES,
                        net.minecraft.client.renderer.LightTexture.FULL_BRIGHT);
            } catch (RuntimeException broken) {
                if (BROKEN.add(body.getType())) Honeydusk.LOG.warn("{} casts no shadow", body.getType(), broken);
            } finally {
                honeydusk.compat.Unseen.end();
            }
            while (!POSE.clear()) POSE.popPose();
        }
        for (var block : BLOCKS) box(block, eye);
        try (var mesh = into.build()) {
            var corners = mesh == null ? null : mesh.vertexBuffer();
            SunShadows.edges(corners, eye);
            SunCast.bodies(SunShadows.bodyLight(eye), corners, SunShadows.BODY_SIZE);
        }
        into = null;
    }

    private static void gather(ClientLevel level, Vec3 eye) {
        BODIES.clear();
        for (var entity : level.entitiesForRendering()) {
            if (casts(entity) && entity.distanceToSqr(eye) < REACH * REACH) BODIES.add(entity);
        }
        if (BODIES.size() > MOST) {
            BODIES.sort(Comparator.comparingDouble(entity -> entity.distanceToSqr(eye)));
            BODIES.subList(MOST, BODIES.size()).clear();
        }
        long now = System.nanoTime();
        if (now - blocksAt < BLOCKS_NANOS) return;
        blocksAt = now;
        BLOCKS.clear();
        STANDS.values().removeIf(stand -> now - stand.eased > 2_000_000_000L);
        BLOCK_STANDS.values().removeIf(stand -> now - stand.eased > 2_000_000_000L);
        for (int x = Mth.floor(eye.x - REACH) >> 4; x <= Mth.floor(eye.x + REACH) >> 4; x++) {
            for (int z = Mth.floor(eye.z - REACH) >> 4; z <= Mth.floor(eye.z + REACH) >> 4; z++) {
                var chunk = level.getChunk(x, z, ChunkStatus.FULL, false);
                if (!(chunk instanceof net.minecraft.world.level.chunk.LevelChunk held)) continue;
                for (var each : held.getBlockEntities().entrySet()) {
                    if (BLOCKS.size() >= MOST_BLOCKS) return;
                    BlockPos place = each.getKey();
                    var state = each.getValue().getBlockState();
                    // chests, beds and the like are no part of the land's own faces
                    if (state.getRenderShape() == RenderShape.MODEL || state.getBlock() instanceof SignBlock || state.getBlock() instanceof AbstractBannerBlock
                            || state.getBlock() instanceof MovingPistonBlock || place.distToCenterSqr(eye) > REACH * REACH) continue;
                    for (var part : state.getShape(level, place).toAabbs()) BLOCKS.add(part.move(place));
                }
            }
        }
    }

    private static boolean casts(Entity entity) {
        return (entity instanceof LivingEntity || entity instanceof VehicleEntity || entity instanceof ItemEntity || entity instanceof FallingBlockEntity
                || entity instanceof PrimedTnt) && !entity.isInvisible() && !entity.isSpectator() && !BROKEN.contains(entity.getType());
    }



    private static void box(AABB box, Vec3 eye) {
        float x0 = (float) (box.minX - eye.x), y0 = (float) (box.minY - eye.y), z0 = (float) (box.minZ - eye.z);
        float x1 = (float) (box.maxX - eye.x), y1 = (float) (box.maxY - eye.y), z1 = (float) (box.maxZ - eye.z);
        side(x0, y0, z0, x1, y0, z0, x1, y1, z0, x0, y1, z0);
        side(x0, y0, z1, x1, y0, z1, x1, y1, z1, x0, y1, z1);
        side(x0, y0, z0, x0, y0, z1, x0, y1, z1, x0, y1, z0);
        side(x1, y0, z0, x1, y0, z1, x1, y1, z1, x1, y1, z0);
        side(x0, y0, z0, x1, y0, z0, x1, y0, z1, x0, y0, z1);
        side(x0, y1, z0, x1, y1, z0, x1, y1, z1, x0, y1, z1);
    }

    private static void side(float ax, float ay, float az, float bx, float by, float bz, float cx, float cy, float cz, float dx, float dy, float dz) {
        into.addVertex(ax, ay, az);
        into.addVertex(bx, by, bz);
        into.addVertex(cx, cy, cz);
        into.addVertex(dx, dy, dz);
    }

    // the light a creature is drawn in, less of the sky's where the land stands between it and the sun
    public static int shaded(int light, Entity entity, float partial) {
        lit = 1.0f;
        if (SunShadows.shown() <= 0.0f) return light;
        long now = System.nanoTime();
        var stand = STANDS.computeIfAbsent(entity.getId(), id -> new Stand());
        if (now - stand.looked > LOOK_NANOS) look(stand, now, entity.level(), entity.getPosition(partial).add(0.0, entity.getBbHeight() * 0.6, 0.0), entity);
        lit = stand.eased(now);
        return shaded(light, lit);
    }

    // the light a chest, a bed and the like is drawn in
    public static int shaded(int light, BlockPos place) {
        var level = Minecraft.getInstance().level;
        if (SunShadows.shown() <= 0.0f || level == null || (light >> 20 & 15) == 0) return light;
        long now = System.nanoTime();
        var stand = BLOCK_STANDS.computeIfAbsent(place.asLong(), at -> new Stand());
        if (now - stand.looked > BLOCK_LOOK_NANOS) {
            var shape = level.getBlockState(place).getShape(level, place);
            double top = shape.isEmpty() ? 1.0 : shape.bounds().maxY;
            look(stand, now, level, Vec3.atLowerCornerWithOffset(place, 0.5, top + 0.02, 0.5), Minecraft.getInstance().player);
        }
        return shaded(light, stand.eased(now));
    }

    private static void look(Stand stand, long now, Level level, Vec3 from, Entity entity) {
        var to = from.add(SunShadows.toward(0) * SIGHT, SunShadows.toward(1) * SIGHT, SunShadows.toward(2) * SIGHT);
        stand.target = level.clip(new ClipContext(from, to, ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, entity)).getType() == HitResult.Type.MISS ? 1.0f : 0.0f;
        if (stand.looked == 0L) stand.lit = stand.target;
        stand.looked = now;
    }

    private static int shaded(int light, float lit) {
        int sky = light >> 20 & 15;
        int left = Math.round(sky - Math.max(0.0f, sky - SunShadows.skyInShade()) * SunShadows.shown() * (1.0f - lit));
        return light & ~(15 << 20) | left << 20;
    }

    // the round shadow under a creature gives way to its real one, and stays where the sun does not reach
    public static float rounded(float strength, double distanceSq) {
        float amount = SunShadows.shown();
        if (amount <= 0.0f || strength <= 0.0f) return strength;
        float near = 1.0f - Math.clamp((float) (Math.sqrt(distanceSq) - FULL) / (REACH - 2.0f - FULL), 0.0f, 1.0f);
        float left = 1.0f - amount * lit * near;
        return left < 0.02f ? 0.0f : strength * Math.min(1.0f, left);
    }
}
