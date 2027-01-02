package honeydusk.visuals;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import honeydusk.HoneyduskOptions;
import it.unimi.dsi.fastutil.floats.FloatArrayList;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.Sheep;
import org.joml.Matrix3f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

// a creature's own surface, clothes and armour with it, cut into tiles of its textures: a blow knocks a few off it, and in death the whole body comes apart, tile by tile, down the wind
public final class Husks {
    // the most tiles a body comes apart into, and how many a blow knocks off
    private static final int BODY = 280, BLOW = 8;
    // more bodies than this in one tick go the game's own way
    private static final int BLOWS = 6, DEATHS = 8;
    // a body of fewer tiles than this would only look broken
    private static final int FEWEST = 50;
    private static final double FAR = 28.0;
    // ticks from the first tile to go until the last
    private static final float CRUMBLES = 16.0f;
    private static final int KEPT = 14;

    // one picture a creature is drawn with, and the quads drawn with it: for each corner its place, its place on the
    // picture and the way its face looks (x y z u v nx ny nz)
    private record Coat(ResourceLocation texture, int tint, FloatArrayList corners) {}

    private static final List<Coat> COATS = new ArrayList<>();
    private static final Map<RenderType, Coat> BY_TYPE = new IdentityHashMap<>();
    // where a coat put on later already has a tile
    private static final LongOpenHashSet COVERED = new LongOpenHashSet();

    private static final VertexConsumer DROPPED = new honeydusk.compat.VertexSink() {
        @Override public VertexConsumer addVertex(float x, float y, float z) { return this; }
        @Override public VertexConsumer setColor(int red, int green, int blue, int alpha) { return this; }
        @Override public VertexConsumer setUv(float u, float v) { return this; }
        @Override public VertexConsumer setUv1(int u, int v) { return this; }
        @Override public VertexConsumer setUv2(int u, int v) { return this; }
        @Override public VertexConsumer setNormal(float x, float y, float z) { return this; }
    };

    // 1.21.1 draws a creature straight into buffers: these keep what goes onto a picture of the creature and drop the rest
    private static final MultiBufferSource SHAPES = type -> {
        var known = BY_TYPE.get(type);
        if (known == null && !BY_TYPE.containsKey(type)) {
            var texture = texture(type);
            known = texture == null ? null : new Coat(texture, -1, new FloatArrayList());
            BY_TYPE.put(type, known);
            if (known != null) COATS.add(known);
        }
        return known == null ? DROPPED : new Corners(known);
    };


    private static final class Corners implements honeydusk.compat.VertexSink {
        private final Coat coat;
        private int tint = -1;

        Corners(Coat coat) { this.coat = coat; }

        @Override
        public VertexConsumer addVertex(float x, float y, float z) {
            var corners = coat.corners();
            corners.add(x);
            corners.add(y);
            corners.add(z);
            corners.add(0.0f);
            corners.add(0.0f);
            corners.add(0.0f);
            corners.add(1.0f);
            corners.add(0.0f);
            return this;
        }

        private void set(int from, float... values) {
            var corners = coat.corners();
            int at = corners.size() - 8 + from;
            if (at < from) return;
            for (float value : values) corners.set(at++, value);
        }

        @Override
        public VertexConsumer setColor(int red, int green, int blue, int alpha) {
            if (tint == -1 && coat.corners().size() == 8) COATS.set(COATS.indexOf(coat), new Coat(coat.texture(), honeydusk.compat.ARGB.color(alpha, red, green, blue), coat.corners()));
            tint = 0;
            return this;
        }

        @Override public VertexConsumer setUv(float u, float v) { set(3, u, v); return this; }

        @Override public VertexConsumer setUv1(int u, int v) { return this; }

        @Override public VertexConsumer setUv2(int u, int v) { return this; }

        @Override public VertexConsumer setNormal(float x, float y, float z) { set(5, x, y, z); return this; }
    }

    // the picture of a shape: only the creature's own materials, not its shadow, a sheen, a glow or its name
    private static ResourceLocation texture(RenderType type) {
        String name = honeydusk.compat.RenderTypes.name(type);
        if (!(name.startsWith("entity_") || name.startsWith("armor_") || name.startsWith("item_entity")) || name.contains("shadow") || name.contains("glint")
                || name.contains("emissive") || name.contains("eyes")) return null;
        return honeydusk.compat.RenderTypes.texture(type);
    }

    private static final int WEIGHS = 0, FALLS = 1, STRUCK = 2;
    // soft bodies turn to flakes, bones and iron fall in a heap, slime hops
    private static final int SOFT = 0, HARD = 1, SLIMY = 2;
    private static final Vector3f A = new Vector3f(), B = new Vector3f(), C = new Vector3f(), D = new Vector3f();
    private static final Matrix3f TURN = new Matrix3f();
    private static final Quaternionf QUATERNION = new Quaternionf();
    private static final float[] kept = new float[BLOW * KEPT];
    private static final Coat[] keptCoats = new Coat[BLOW];

    private static int doing, matter, light, seen, struck;
    private static float area, tile, towardX, towardZ, windX, windZ, reach, tall;
    private static double baseX, baseY, baseZ;
    private static boolean open, directed, charred;
    private static Cut.Skin skin;
    private static Coat coat;
    private static long tick;
    private static int blows, deaths;

    private Husks() {}

    private static boolean near(ClientLevel level, LivingEntity entity) {
        var viewer = Minecraft.getInstance().getCameraEntity();
        if (level.getGameTime() != tick) {
            tick = level.getGameTime();
            blows = deaths = 0;
        }
        return viewer != null && viewer.distanceToSqr(entity) < FAR * FAR;
    }

    // walks over the creature as it is drawn right now. Nothing when it is not drawn from a model
    @SuppressWarnings({"unchecked", "rawtypes"})
    private static boolean walk(ClientLevel level, LivingEntity entity, boolean weigh, int then) {
        var game = Minecraft.getInstance();
        if (entity.isInvisible()) return false;
        COATS.clear();
        BY_TYPE.clear();
        var dispatcher = game.getEntityRenderDispatcher();
        boolean shadows = game.options.entityShadows().get();
        honeydusk.compat.Unseen.begin();
        try {
            // the creature as it stands right now, round its own feet
            game.options.entityShadows().set(false);
            dispatcher.render(entity, 0.0, 0.0, 0.0, entity.getYRot(), 1.0f, new PoseStack(), SHAPES, LightTexture.FULL_BRIGHT);
        } catch (RuntimeException failed) {
            return false;
        } finally {
            honeydusk.compat.Unseen.end();
            game.options.entityShadows().set(shadows);
        }
        COATS.removeIf(coat -> coat.corners().size() < 32);
        if (COATS.isEmpty()) return false;
        String name = BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType()).getPath();
        matter = name.contains("skeleton") || name.contains("golem") || name.contains("shulker") || name.contains("armor_stand") ? HARD : name.contains("slime") || name.contains("magma") ? SLIMY : SOFT;
        baseX = entity.getX();
        baseY = entity.getY();
        baseZ = entity.getZ();
        tall = entity.getBbHeight();
        light = Shards.lightAt(level, baseX, baseY + Math.min(0.5, tall * 0.5), baseZ);
        open = Shards.open(level, baseX, baseY + tall * 0.5, baseZ);
        charred = entity.isOnFire();
        reach = Math.max(entity.getBbWidth(), tall) * 0.6f + 0.1f;
        windX = Wind.x(level);
        windZ = Wind.z(level);
        float wind = Mth.sqrt(windX * windX + windZ * windZ);
        if (wind > 1.0e-3f) {
            windX /= wind;
            windZ /= wind;
        }
        if (weigh) {
            doing = WEIGHS;
            area = 0.0f;
            coats();
            if (area <= 0.0f) return false;
            // whole pixels of the creature, more of them to a tile the larger it is
            tile = Math.max(2.0f, (float) Math.ceil(Math.sqrt(area / Shards.some(Math.min(BODY, Shards.free() / 2))) * 1.08));
        }
        doing = then;
        coats();
        return true;
    }

    // from the outermost inwards
    private static void coats() {
        COVERED.clear();
        for (int at = COATS.size() - 1; at >= 0; at--) {
            coat = COATS.get(at);
            skin = Cut.skin(coat.texture());
            var corners = coat.corners();
            for (int quad = 0; quad + 32 <= corners.size(); quad += 32) cube(corners, quad);
        }
    }

    // whether nothing lies over this spot yet. the same spot of two coats falls into the same small box
    private static boolean uncovered(float x, float y, float z) {
        return COVERED.add((long) Math.round(x * 64.0f + D.x() * 4.0f + 8192.0f) << 42 | (long) Math.round(y * 64.0f + D.y() * 4.0f + 8192.0f) << 21 | Math.round(z * 64.0f + D.z() * 4.0f + 8192.0f));
    }

    // one quad of the creature as it was drawn: its first, second and last corner span it
    private static void cube(FloatArrayList corners, int at) {
        int first = at, second = at + 8, last = at + 24;
        A.set(corners.getFloat(first), corners.getFloat(first + 1), corners.getFloat(first + 2));
        B.set(corners.getFloat(second), corners.getFloat(second + 1), corners.getFloat(second + 2)).sub(A);
        C.set(corners.getFloat(last), corners.getFloat(last + 1), corners.getFloat(last + 2)).sub(A);
        float firstU = corners.getFloat(first + 3), firstV = corners.getFloat(first + 4), secondU = corners.getFloat(second + 3), lastV = corners.getFloat(last + 4);
        {
            float wide = B.length() * 16.0f, high = C.length() * 16.0f;
            if (wide < 0.5f || high < 0.5f) return;
            B.div(wide);
            C.div(high);
            // straight out of the body
            D.set(corners.getFloat(first + 5), corners.getFloat(first + 6), corners.getFloat(first + 7));
            float step = doing == FALLS ? tile : 2.0f;
            if (doing == STRUCK && directed && D.x() * towardX + D.z() * towardZ < 0.2f) return;
            for (float along = 0.0f; along < wide - 0.4f; along += step) {
                float w = Math.min(step, wide - along);
                for (float down = 0.0f; down < high - 0.4f; down += step) {
                    float h = Math.min(step, high - down), u0 = Mth.lerp(along / wide, firstU, secondU), u1 = Mth.lerp((along + w) / wide, firstU, secondU), v0 = Mth.lerp(down / high, firstV, lastV),
                            v1 = Mth.lerp((down + h) / high, firstV, lastV);
                    if (!skin.at((u0 + u1) * 0.5f, (v0 + v1) * 0.5f)) continue;
                    // half a pixel into the body from its surface
                    float x = A.x() + B.x() * (along + w * 0.5f) + C.x() * (down + h * 0.5f) - D.x() * 0.03f, y = A.y() + B.y() * (along + w * 0.5f) + C.y() * (down + h * 0.5f) - D.y() * 0.03f,
                            z = A.z() + B.z() * (along + w * 0.5f) + C.z() * (down + h * 0.5f) - D.z() * 0.03f;
                    if (!uncovered(x, y, z)) continue;
                    if (doing == WEIGHS) area += w * h;
                    else if (doing == FALLS) crumble(x, y, z, w, h, u0, v0, u1, v1);
                    else strike(x, y, z, w, h, u0, v0, u1, v1);
                }
            }
        }
    }

    private static void face() {
        var random = Shards.RANDOM;
        float bx = B.x() * 16.0f, by = B.y() * 16.0f, bz = B.z() * 16.0f, cx = C.x() * 16.0f, cy = C.y() * 16.0f, cz = C.z() * 16.0f;
        TURN.set(bx, by, bz, cx, cy, cz, by * cz - bz * cy, bz * cx - bx * cz, bx * cy - by * cx);
        QUATERNION.setFromNormalized(TURN).normalize();
    }

    private static int hue(Coat coat) { return charred ? 0x6A5A54 : coat.tint() & 0xFFFFFF; }

    // one tile of a dead body: it hangs where it was until its turn comes
    private static void crumble(float x, float y, float z, float w, float h, float u0, float v0, float u1, float v1) {
        var random = Shards.RANDOM;
        int slot = Shards.add(coat.texture(), baseX + x, baseY + y, baseZ + z, w, h, 1.0f, u0, v0, u1, v1, hue(coat), light);
        if (slot < 0) return;
        face();
        Shards.turned(slot, QUATERNION.x, QUATERNION.y, QUATERNION.z, QUATERNION.w);
        Shards.flushed(slot);
        Shards.open(slot, open);
        if (matter == SOFT) {
            // the side the wind comes from goes first
            float along = net.minecraft.util.Mth.clamp((x * windX + z * windZ) / reach * 0.5f + 0.5f, 0.0f, 1.0f);
            Shards.waits(slot, 1 + (int) (along * CRUMBLES + random.nextFloat() * 5.0f));
            Shards.moves(slot, open ? 0.0075f : 0.02f, 0.93f, 0.05f, 1.0f, 34 + random.nextInt(26));
            Shards.tumbles(slot, 0.35f);
            Shards.push(slot, D.x() * 0.02, 0.02 + random.nextDouble() * 0.05, D.z() * 0.02);
            Shards.pushSome(slot, 0.03, 0.02);
        } else {
            // what was on top is the last to come down
            Shards.waits(slot, 1 + (int) (net.minecraft.util.Mth.clamp(y / Math.max(0.4f, reach), 0.0f, 1.0f) * 6.0f + random.nextFloat() * 4.0f));
            Shards.moves(slot, 0.044f, 0.985f, matter == SLIMY ? 0.72f : 0.3f, 0.0f, 62 + random.nextInt(34));
            Shards.tumbles(slot, 0.4f);
            Shards.push(slot, D.x() * 0.04, D.y() * 0.02, D.z() * 0.04);
            Shards.pushSome(slot, 0.04, 0.03);
        }
    }

    // a tile a blow may knock off: of all that are struck a few are kept by chance
    private static void strike(float x, float y, float z, float w, float h, float u0, float v0, float u1, float v1) {
        if (directed && (y < tall * 0.25f || y > tall * 0.95f)) return;
        int at = seen++ < BLOW ? seen - 1 : Shards.RANDOM.nextInt(seen);
        if (at >= BLOW) return;
        face();
        keptCoats[at] = coat;
        at *= KEPT;
        float[] one = {x, y, z, w, h, u0, v0, u1, v1, QUATERNION.x, QUATERNION.y, QUATERNION.z, QUATERNION.w};
        System.arraycopy(one, 0, kept, at, one.length);
    }

    public static void hurt(LivingEntity entity, DamageSource source) {
        if (!(entity.level() instanceof ClientLevel level) || !HoneyduskOptions.creatureCrumbs() || !near(level, entity) || ++blows > BLOWS) return;
        var game = Minecraft.getInstance();
        if (entity == game.getCameraEntity() && game.options.getCameraType().isFirstPerson()) return;
        if (source.is(DamageTypeTags.IS_DROWNING)) return;
        if (source.is(DamageTypeTags.IS_FALL)) Crumbs.knock(level, entity.getX(), entity.getY(), entity.getZ(), Shards.some(10), 0.09);
        blow(level, entity, source.getSourcePosition(), source.is(DamageTypeTags.IS_FIRE));
    }

    private static void blow(ClientLevel level, LivingEntity entity, net.minecraft.world.phys.Vec3 from, boolean burning) {
        directed = from != null;
        if (directed) {
            double dx = from.x - entity.getX(), dz = from.z - entity.getZ(), size = Math.sqrt(dx * dx + dz * dz);
            directed = size > 0.05;
            towardX = (float) (dx / Math.max(size, 0.05));
            towardZ = (float) (dz / Math.max(size, 0.05));
        }
        seen = 0;
        if (!walk(level, entity, false, STRUCK)) return;
        var random = Shards.RANDOM;
        int count = Shards.some(Math.min(BLOW, seen));
        for (int at = 0; at < count; at++) {
            int k = at * KEPT;
            int slot = Shards.add(keptCoats[at].texture(), baseX + kept[k], baseY + kept[k + 1], baseZ + kept[k + 2], kept[k + 3], kept[k + 4], 1.0f, kept[k + 5], kept[k + 6], kept[k + 7], kept[k + 8], hue(keptCoats[at]), light);
            if (slot < 0) return;
            Shards.turned(slot, kept[k + 9], kept[k + 10], kept[k + 11], kept[k + 12]);
            Shards.moves(slot, 0.04f, 0.975f, matter == SLIMY ? 0.7f : matter == HARD ? 0.32f : 0.15f, 0.0f, 28 + random.nextInt(22));
            Shards.tumbles(slot, 0.6f);
            Shards.flushed(slot);
            // off to the sides and back towards where the blow came from
            float outX = directed ? towardX : kept[k] / reach, outZ = directed ? towardZ : kept[k + 2] / reach, side = (random.nextFloat() - 0.5f) * 0.18f;
            Shards.push(slot, outX * 0.06 - outZ * side, 0.06 + random.nextDouble() * 0.09, outZ * 0.06 + outX * side);
        }
        if (woolly(entity)) Crumbs.tufts(level, (Sheep) entity, 7, 0.08);
        if (burning) for (int at = Shards.some(4); at > 0; at--) Lamps.ember(baseX + (random.nextDouble() - 0.5) * entity.getBbWidth(), baseY + random.nextDouble() * tall, baseZ + (random.nextDouble() - 0.5) * entity.getBbWidth(), 0.03, false, open);
    }

    private static boolean woolly(LivingEntity entity) { return entity instanceof Sheep sheep && !sheep.isSheared() && !sheep.isBaby(); }

    // whether the body comes apart here in place of the game's puff
    public static boolean falls(LivingEntity entity) {
        if (!(entity.level() instanceof ClientLevel level) || !HoneyduskOptions.creatureCrumbs()) return false;
        return near(level, entity) && deaths < DEATHS && Shards.free() / 2 > FEWEST && ++deaths > 0 && crumble(level, entity);
    }

    private static boolean crumble(ClientLevel level, LivingEntity entity) {
        if (!walk(level, entity, true, FALLS)) return false;
        var random = Shards.RANDOM;
        if (woolly(entity)) Crumbs.tufts(level, (Sheep) entity, 44, 0.05);
        if (charred) for (int at = Shards.some(12); at > 0; at--) Lamps.ember(baseX + (random.nextDouble() - 0.5) * reach, baseY + random.nextDouble() * 0.5, baseZ + (random.nextDouble() - 0.5) * reach, 0.04, false, open);
        return true;
    }

    // the creature the player looks at, or the nearest one, comes apart or loses a few bits, and lives on
    public static boolean test(ClientLevel level, boolean whole) {
        var game = Minecraft.getInstance();
        LivingEntity chosen = game.crosshairPickEntity instanceof LivingEntity looked ? looked : null;
        if (chosen == null) {
            double best = 256.0;
            for (var entity : level.entitiesForRendering()) {
                if (!(entity instanceof LivingEntity living) || entity == game.getCameraEntity()) continue;
                double away = game.getCameraEntity().distanceToSqr(entity);
                if (away < best) {
                    best = away;
                    chosen = living;
                }
            }
        }
        if (chosen == null) return false;
        if (whole) return crumble(level, chosen);
        blow(level, chosen, game.getCameraEntity().position(), false);
        return true;
    }
}
