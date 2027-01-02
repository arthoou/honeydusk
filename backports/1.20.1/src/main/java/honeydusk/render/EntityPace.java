package honeydusk.render;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import honeydusk.HoneyduskOptions;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import java.util.ArrayList;
import it.unimi.dsi.fastutil.objects.Reference2ObjectLinkedOpenHashMap;
import java.util.Comparator;
import java.util.IdentityHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ItemFrame;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.lwjgl.system.MemoryUtil;

// Creatures and things farther off are posed at a slower pace than the frames: between poses their last mesh is drawn
// again. 1.21.1 draws a creature straight into the frame's buffers, so a pose is taken down by standing in for those
// buffers while the creature is drawn; what it wrote goes into pools of one material each, drawn in one go after the
// creatures and things of the frame. A creature that wrote anything that cannot be kept (see within) is drawn as usual.
public final class EntityPace {
    // nearer than this, in blocks, a creature is posed in every frame
    private static final double CLOSE = 6.0;
    // beyond this, in blocks, a creature is posed at the slower pace
    private static final double FAR = 16.0;
    // the longest a pose is kept, in nanoseconds: within the far distance, and beyond it. a frame of a 60 hertz screen fits twice into the longer one
    private static final long NEAR_KEEP = 1_000_000_000L / 58L;
    private static final long FAR_KEEP = 1_000_000_000L / 29L;
    // longer kept poses make the frames of a crowd shorter, and shorter frames let poses be kept longer: one step more is tried for this many frames
    private static final int TRIAL = 16;
    // how long goes by before the next try, twice as long each time
    private static final long FIRST_REST = 1_000_000_000L, LONGEST_REST = 8_000_000_000L;
    // fewer creatures than this do not make a frame long
    private static final int CROWD = 100;
    // frames a creature may stay out of the frame before it is forgotten
    private static final int FORGET = 120;
    // how long a thing at rest goes before it is posed again to see that it is still the same, in nanoseconds
    private static final long LOOK_AGAIN = 2_000_000_000L;
    // blocks the camera goes from the point the poses are laid out from before they are laid out anew
    private static final double STRAY = 16.0;
    private static final int BYTES = CubeVertices.VERTEX_BYTES;

    private static final class Pool {
        final RenderType type;
        long memory;
        int room, end, held;
        // the pools are drawn from the lowest layer up: a coat painted over a body of the same shape has to come after it
        int layer;
        final Int2ObjectOpenHashMap<IntArrayList> spare = new Int2ObjectOpenHashMap<>();

        Pool(RenderType type) { this.type = type; }

        int take(int vertices) {
            held++;
            IntArrayList fitting = spare.get(vertices);
            if (fitting != null && !fitting.isEmpty()) return fitting.removeInt(fitting.size() - 1);
            int first = end;
            end += vertices;
            if (end > room) {
                int wider = Math.max(end, Math.max(4096, room + room / 2));
                memory = MemoryUtil.nmemRealloc(memory, (long) wider * BYTES);
                MemoryUtil.memSet(memory + (long) room * BYTES, 0, (long) (wider - room) * BYTES);
                room = wider;
            }
            return first;
        }

        void close() {
            if (memory != 0L) MemoryUtil.nmemFree(memory);
            memory = 0L;
        }
    }

    private static final class Slot {
        final Pool pool;
        int first = -1, room, used;

        Slot(Pool pool) { this.pool = pool; }

        void release() {
            if (first < 0) return;
            // a zeroed vertex draws nothing: the quad it is part of has no area
            MemoryUtil.memSet(pool.memory + (long) first * BYTES, 0, (long) used * BYTES);
            if (--pool.held == 0) {
                pool.end = 0;
                pool.spare.clear();
            } else {
                pool.spare.computeIfAbsent(room, size -> new IntArrayList()).add(first);
            }
            first = -1;
            used = 0;
        }
    }

    private static final class Kept {
        final ArrayList<Slot> slots = new ArrayList<>();
        // its shadow, drawn again in every frame the pose is kept (a shadow blends, so it cannot go into a pool)
        final Taken shadow = new Taken(null);
        RenderType shadowType;
        long posedAt;
        int glowAt = -1;
        boolean glowing;
        double camX, camY, camZ;
        int frame = -1, asked = -1;
        boolean fit;
        AtRest.Look look;
        boolean checked;

        void release() {
            for (Slot slot : slots) slot.release();
            slots.clear();
            shadow.count = 0;
            shadowType = null;
            checked = false;
        }
    }

    private static final Int2ObjectOpenHashMap<Kept> CREATURES = new Int2ObjectOpenHashMap<>();
    private static final Long2ObjectOpenHashMap<Kept> BLOCKS = new Long2ObjectOpenHashMap<>();
    private static final ArrayList<Kept> AGAIN = new ArrayList<>();
    private static final IdentityHashMap<RenderType, Pool> POOLS = new IdentityHashMap<>();
    private static final ArrayList<Pool> LAYERS = new ArrayList<>();
    private static final int MOST_LAYERS = 32;
    private static boolean unsorted;
    // what the creature being posed wrote, by material, in the order it was written
    private static final Reference2ObjectLinkedOpenHashMap<RenderType, Taken> TAKING = new Reference2ObjectLinkedOpenHashMap<>();
    private static final ArrayList<Taken> SPARE = new ArrayList<>();
    private static boolean thick, stale, on;
    private static Kept taking;
    private static MultiBufferSource real;
    private static Object world;
    private static int frame, made;
    private static int trial, goal, held;
    private static long now = System.nanoTime(), steadyNanos = 16_000_000L, restUntil = now, rest = FIRST_REST;
    private static double camX, camY, camZ, baseX, baseY, baseZ;
    // 1.20.1 draws a creature with the view's turn (and its bobbing) already in the pose, where 1.21 keeps it in the model
    // view: a kept pose is stored without it and given the turn of the frame it is drawn again in
    private static final Matrix4f VIEW = new Matrix4f(), UNVIEW = new Matrix4f();
    private static final Matrix3f TURN = new Matrix3f(), UNTURN = new Matrix3f();

    private EntityPace() {}

    public static boolean keeps(Entity entity, double eyeX, double eyeY, double eyeZ) {
        if (!on || thick) return false;
        double dx = entity.getX() - eyeX, dy = entity.getY() - eyeY, dz = entity.getZ() - eyeZ, apart = dx * dx + dy * dy + dz * dz;
        Kept kept = CREATURES.get(entity.getId());
        if (kept == null || !kept.fit || kept.frame != frame || kept.look == null && apart < CLOSE * CLOSE || !paced(entity, kept)) return false;
        if (kept.look != null) return rests(kept, entity.getId());
        return keeps(kept, apart, entity.getId());
    }

    public static boolean keeps(BlockEntity block, boolean breaking, boolean near) {
        if (!on || thick || breaking || !near) return false;
        BlockPos at = block.getBlockPos();
        Kept kept = BLOCKS.get(at.asLong());
        if (kept != null && kept.fit && kept.frame == frame && kept.look != null) return rests(kept, at.hashCode());
        double dx = at.getX() + 0.5 - camX, dy = at.getY() + 0.5 - camY, dz = at.getZ() + 0.5 - camZ;
        return keeps(kept, dx * dx + dy * dy + dz * dz, at.hashCode());
    }

    // a thing at rest keeps its mesh at any distance, and is posed now and then to see that nothing unknown moves it
    private static boolean rests(Kept kept, int turn) {
        if (!kept.look.same()) {
            kept.look = null;
            kept.checked = false;
            return false;
        }
        if (now - kept.posedAt > LOOK_AGAIN + (turn & 63) * (LOOK_AGAIN >> 6)) {
            kept.checked = true;
            return false;
        }
        again(kept);
        return true;
    }

    private static void again(Kept kept) {
        if (kept.asked == frame) return;
        kept.asked = frame;
        AGAIN.add(kept);
    }

    private static boolean keeps(Kept kept, double apart, int turn) {
        if (kept == null || !kept.fit || kept.frame != frame || apart < CLOSE * CLOSE) return false;
        long keep = apart < FAR * FAR ? NEAR_KEEP : FAR_KEEP;
        int turns = (int) Math.min(64L, keep / Math.max(1L, steadyNanos));
        if (trial > 0 && apart >= FAR * FAR) turns = Math.max(turns, goal);
        if (turns < 2 || Math.floorMod(frame + turn, turns) == 0 || now - kept.posedAt > keep * 2L) return false;
        again(kept);
        return true;
    }

    private static boolean paced(Entity entity, Kept kept) {
        if (entity instanceof LivingEntity living) {
            if (entity instanceof Player || living.hurtTime > 0 || living.deathTime > 0) return false;
        } else if (!(entity instanceof ItemEntity) && !(entity instanceof ItemFrame)) {
            return false;
        }
        if (entity == Minecraft.getInstance().getCameraEntity()) return false;
        if (kept == null) return !entity.isCurrentlyGlowing();
        if (kept.glowAt != entity.tickCount) {
            kept.glowAt = entity.tickCount;
            kept.glowing = entity.isCurrentlyGlowing();
        }
        return !kept.glowing;
    }

    public static void letGo() {
        stale = true;
        world = null;
    }

    // before the creatures of a frame, with the camera's place
    public static void begin(double x, double y, double z, Matrix4f view, Matrix3f turn) {
        on = HoneyduskOptions.creaturePace();
        VIEW.set(view);
        VIEW.invert(UNVIEW);
        TURN.set(turn);
        TURN.invert(UNTURN);
        if (!on) {
            if (!CREATURES.isEmpty() || !BLOCKS.isEmpty() || !POOLS.isEmpty()) clear();
            return;
        }
        Object level = Minecraft.getInstance().level;
        if (level != world || stale) {
            stale = false;
            world = level;
            clear();
        }
        camX = x;
        camY = y;
        camZ = z;
        made = 0;
        thick = Minecraft.getInstance().getCameraEntity() instanceof LivingEntity viewer && (viewer.isEyeInFluid(FluidTags.WATER) || viewer.isEyeInFluid(FluidTags.LAVA)
                || viewer.isInPowderSnow || viewer.hasEffect(MobEffects.BLINDNESS) || viewer.hasEffect(MobEffects.DARKNESS));
        if (Math.abs(x - baseX) > STRAY || Math.abs(y - baseY) > STRAY || Math.abs(z - baseZ) > STRAY) rebase(Math.floor(x), Math.floor(y), Math.floor(z));
    }

    private static void rebase(double x, double y, double z) {
        float dx = (float) (baseX - x), dy = (float) (baseY - y), dz = (float) (baseZ - z);
        for (Pool pool : POOLS.values()) shift(pool.memory, pool.end, dx, dy, dz);
        baseX = x;
        baseY = y;
        baseZ = z;
    }

    // each vertex moved by the given step and then turned: the place by the matrix, the normal by the turn
    private static void place(long memory, int vertices, Matrix4f matrix, Matrix3f turn, float dx, float dy, float dz) {
        for (long at = memory, end = at + (long) vertices * BYTES; at < end; at += BYTES) {
            float x = MemoryUtil.memGetFloat(at) + dx, y = MemoryUtil.memGetFloat(at + 4L) + dy, z = MemoryUtil.memGetFloat(at + 8L) + dz;
            MemoryUtil.memPutFloat(at, matrix.m00() * x + matrix.m10() * y + matrix.m20() * z + matrix.m30());
            MemoryUtil.memPutFloat(at + 4L, matrix.m01() * x + matrix.m11() * y + matrix.m21() * z + matrix.m31());
            MemoryUtil.memPutFloat(at + 8L, matrix.m02() * x + matrix.m12() * y + matrix.m22() * z + matrix.m32());
            float nx = MemoryUtil.memGetByte(at + 32L) / 127.0f, ny = MemoryUtil.memGetByte(at + 33L) / 127.0f, nz = MemoryUtil.memGetByte(at + 34L) / 127.0f;
            MemoryUtil.memPutByte(at + 32L, Taken.normal(turn.m00() * nx + turn.m10() * ny + turn.m20() * nz));
            MemoryUtil.memPutByte(at + 33L, Taken.normal(turn.m01() * nx + turn.m11() * ny + turn.m21() * nz));
            MemoryUtil.memPutByte(at + 34L, Taken.normal(turn.m02() * nx + turn.m12() * ny + turn.m22() * nz));
        }
    }

    private static void shift(long memory, int vertices, float dx, float dy, float dz) {
        for (long at = memory, end = at + (long) vertices * BYTES; at < end; at += BYTES) {
            MemoryUtil.memPutFloat(at, MemoryUtil.memGetFloat(at) + dx);
            MemoryUtil.memPutFloat(at + 4L, MemoryUtil.memGetFloat(at + 4L) + dy);
            MemoryUtil.memPutFloat(at + 8L, MemoryUtil.memGetFloat(at + 8L) + dz);
        }
    }

    // the buffers a creature is drawn into: the frame's own, or, while its pose is taken down, ones that keep what it writes
    public static MultiBufferSource take(Entity entity, MultiBufferSource buffers) {
        if (!on || thick || !paced(entity, CREATURES.get(entity.getId()))) return buffers;
        Kept kept = CREATURES.get(entity.getId());
        if (kept == null) CREATURES.put(entity.getId(), kept = new Kept());
        if (kept.look == null && entity instanceof ItemFrame frame) kept.look = AtRest.of(frame);
        return take(kept, buffers);
    }

    public static MultiBufferSource take(BlockEntity block, boolean breaking, MultiBufferSource buffers) {
        if (!on || thick || breaking) return buffers;
        long at = block.getBlockPos().asLong();
        Kept kept = BLOCKS.get(at);
        if (kept == null) BLOCKS.put(at, kept = new Kept());
        if (kept.look == null) kept.look = AtRest.of(block);
        return take(kept, buffers);
    }

    private static MultiBufferSource take(Kept kept, MultiBufferSource buffers) {
        kept.posedAt = now;
        kept.camX = camX;
        kept.camY = camY;
        kept.camZ = camZ;
        kept.frame = frame + 1;
        kept.fit = true;
        taking = kept;
        real = buffers;
        return type -> {
            Taken taken = TAKING.get(type);
            if (taken == null) {
                taken = SPARE.isEmpty() ? new Taken(type) : SPARE.remove(SPARE.size() - 1).as(type);
                TAKING.put(type, taken);
            }
            return taken;
        };
    }

    // after the creature or thing was drawn: what it wrote goes to the pools, or, where it cannot be kept, to the frame
    public static void taken() {
        Kept kept = taking;
        if (kept == null) return;
        taking = null;
        RenderType shadowType = null;
        for (var taken : TAKING.values()) {
            if (taken.count == 0) continue;
            if (shadow(taken.type)) {
                if (shadowType != null) kept.fit = false;
                shadowType = taken.type;
            } else if (!pooled(taken.type)) kept.fit = false;
        }
        if (TAKING.isEmpty()) kept.fit = false;
        if (kept.fit) {
            made++;
            int filled = 0;
            for (var taken : TAKING.values()) if (taken.count > 0) place(taken.memory, taken.count, UNVIEW, UNTURN, 0.0f, 0.0f, 0.0f);
            kept.shadowType = shadowType;
            kept.shadow.count = 0;
            for (var taken : TAKING.values()) {
                if (taken.count == 0) continue;
                if (taken.type == shadowType) {
                    kept.shadow.copyOf(taken);
                    continue;
                }
                filled = write(kept, filled, taken);
            }
            int layer = 0;
            for (int at = 0; at < filled; at++) {
                Pool pool = kept.slots.get(at).pool;
                if (pool.layer < layer) {
                    pool.layer = layer;
                    unsorted = true;
                }
                layer = Math.min(MOST_LAYERS, pool.layer + 1);
            }
            while (kept.slots.size() > filled) kept.slots.remove(kept.slots.size() - 1).release();
            kept.checked = false;
            // the pose taken now is drawn from the pool with the kept ones, its shadow right away
            if (shadowType != null) kept.shadow.drawInto(real.getBuffer(shadowType), 0.0f, 0.0f, 0.0f, true);
        } else {
            kept.look = null;
            for (var taken : TAKING.values()) if (taken.count > 0) taken.drawInto(real.getBuffer(taken.type), 0.0f, 0.0f, 0.0f, false);
            kept.release();
        }
        for (var taken : TAKING.values()) {
            taken.count = 0;
            SPARE.add(taken);
        }
        TAKING.clear();
        real = null;
    }

    // a shadow under a creature: a blend of its own, kept with the creature
    private static boolean shadow(RenderType type) { return type.toString().contains("entity_shadow"); }

    // what a pool can hold: quads of the entity vertex layout drawn without blending
    private static boolean pooled(RenderType type) {
        return type.format() == DefaultVertexFormat.NEW_ENTITY && type.mode() == VertexFormat.Mode.QUADS && !honeydusk.compat.RenderTypes.blends(type)
                && !type.isOutline();
    }

    private static int write(Kept kept, int filled, Taken taken) {
        Pool pool = POOLS.computeIfAbsent(taken.type, Pool::new);
        Slot slot = filled < kept.slots.size() ? kept.slots.get(filled) : null;
        if (slot == null || slot.pool != pool || slot.room < taken.count) {
            if (slot != null) slot.release();
            else kept.slots.add(slot = new Slot(pool));
            if (slot.pool != pool) kept.slots.set(filled, slot = new Slot(pool));
            slot.room = taken.count;
            slot.first = pool.take(taken.count);
        }
        long to = pool.memory + (long) slot.first * BYTES;
        MemoryUtil.memCopy(taken.memory, to, (long) taken.count * BYTES);
        if (slot.used > taken.count) MemoryUtil.memSet(to + (long) taken.count * BYTES, 0, (long) (slot.used - taken.count) * BYTES);
        slot.used = taken.count;
        // laid out from the pools' base rather than from where the camera stands now
        shift(to, taken.count, (float) (camX - baseX), (float) (camY - baseY), (float) (camZ - baseZ));
        return filled + 1;
    }

    // after the creatures and things of a frame: the kept poses and their shadows go to the frame
    public static void again(MultiBufferSource buffers) {
        if (!on) return;
        for (int at = 0, count = AGAIN.size(); at < count; at++) {
            Kept kept = AGAIN.get(at);
            float dx = (float) (kept.camX - camX), dy = (float) (kept.camY - camY), dz = (float) (kept.camZ - camZ);
            kept.frame = frame + 1;
            if (kept.shadowType != null && kept.shadow.count > 0) kept.shadow.drawInto(buffers.getBuffer(kept.shadowType), dx, dy, dz, true);
        }
        float dx = (float) (baseX - camX), dy = (float) (baseY - camY), dz = (float) (baseZ - camZ);
        if (unsorted || LAYERS.size() != POOLS.size()) {
            unsorted = false;
            LAYERS.clear();
            LAYERS.addAll(POOLS.values());
            LAYERS.sort(Comparator.comparingInt(pool -> pool.layer));
        }
        for (Pool pool : LAYERS) draw(pool, buffers, dx, dy, dz);
        FrameStats.posesMade = made;
        FrameStats.posesKept = AGAIN.size();
        AGAIN.clear();
        frame++;
        sweep(CREATURES.values().iterator());
        sweep(BLOCKS.values().iterator());
        long time = System.nanoTime();
        long frameNanos = Math.max(100_000L, Math.min(100_000_000L, time - now));
        steadyNanos += (Math.min(frameNanos, steadyNanos * 2L) - steadyNanos) / (trial > 0 ? 4L : 16L);
        now = time;
        attempt();
    }

    private static void attempt() {
        int turns = (int) Math.min(64L, FAR_KEEP / steadyNanos);
        if (trial > 0) {
            if (turns >= goal) {
                trial = 0;
                restUntil = now;
            } else if (--trial == 0) {
                restUntil = now + rest;
                rest = Math.min(rest * 2L, LONGEST_REST);
            }
        } else {
            if (turns < held && held > 1) {
                restUntil = now;
                rest = FIRST_REST;
            }
            if (turns > 0 && now >= restUntil && FrameStats.posesMade >= CROWD) {
                goal = turns + 1;
                trial = TRIAL;
            }
        }
        held = turns;
    }

    private static void sweep(java.util.Iterator<Kept> each) {
        while (each.hasNext()) {
            Kept kept = each.next();
            if (kept.frame == frame) continue;
            if (!kept.slots.isEmpty() || kept.shadow.count > 0) kept.release();
            if (frame - kept.frame > FORGET) each.remove();
        }
    }

    private static void draw(Pool pool, MultiBufferSource buffers, float dx, float dy, float dz) {
        if (pool.end == 0) return;
        VertexConsumer buffer = buffers.getBuffer(pool.type);
        long to = buffer instanceof CubeVertices direct ? direct.honeydusk$reserve(pool.end) : 0L;
        if (to != 0L) {
            MemoryUtil.memCopy(pool.memory, to, (long) pool.end * BYTES);
            place(to, pool.end, VIEW, TURN, dx, dy, dz);
            return;
        }
        Taken.replay(pool.memory, pool.end, buffer, dx, dy, dz, true);
    }

    private static void clear() {
        for (Pool pool : POOLS.values()) pool.close();
        POOLS.clear();
        LAYERS.clear();
        AtRest.forget();
        CREATURES.clear();
        BLOCKS.clear();
        AGAIN.clear();
        taking = null;
    }

    // What a creature writes into one material while its pose is taken down, in the entity vertex layout (36 bytes:
    // place, colour as the game packs it, texture place, overlay, light, normal).
    private static final class Taken implements honeydusk.compat.VertexSink {
        RenderType type;
        long memory;
        int room, count;
        private boolean open;

        Taken(RenderType type) { this.type = type; }

        Taken as(RenderType type) {
            this.type = type;
            count = 0;
            return this;
        }

        private long at() { return memory + (long) (count - 1) * BYTES; }

        @Override
        public VertexConsumer addVertex(float x, float y, float z) {
            if (count == room) {
                int wider = Math.max(64, room * 2);
                memory = MemoryUtil.nmemRealloc(memory, (long) wider * BYTES);
                room = wider;
            }
            count++;
            long at = at();
            MemoryUtil.memSet(at, 0, BYTES);
            MemoryUtil.memPutFloat(at, x);
            MemoryUtil.memPutFloat(at + 4L, y);
            MemoryUtil.memPutFloat(at + 8L, z);
            // the game's white with no light until told otherwise
            MemoryUtil.memPutInt(at + 12L, -1);
            open = true;
            return this;
        }

        @Override
        public VertexConsumer setColor(int red, int green, int blue, int alpha) {
            if (open) MemoryUtil.memPutInt(at() + 12L, (alpha & 255) << 24 | (blue & 255) << 16 | (green & 255) << 8 | red & 255);
            return this;
        }

        @Override
        public VertexConsumer setUv(float u, float v) {
            if (!open) return this;
            MemoryUtil.memPutFloat(at() + 16L, u);
            MemoryUtil.memPutFloat(at() + 20L, v);
            return this;
        }

        @Override
        public VertexConsumer setUv1(int u, int v) {
            if (open) MemoryUtil.memPutInt(at() + 24L, u & 0xFFFF | v << 16);
            return this;
        }

        @Override
        public VertexConsumer setUv2(int u, int v) {
            if (open) MemoryUtil.memPutInt(at() + 28L, u & 0xFFFF | v << 16);
            return this;
        }

        @Override
        public VertexConsumer setNormal(float x, float y, float z) {
            if (!open) return this;
            long at = at() + 32L;
            MemoryUtil.memPutByte(at, normal(x));
            MemoryUtil.memPutByte(at + 1L, normal(y));
            MemoryUtil.memPutByte(at + 2L, normal(z));
            return this;
        }

        static byte normal(float value) { return (byte) ((int) (net.minecraft.util.Mth.clamp(value, -1.0f, 1.0f) * 127.0f) & 255); }

        void copyOf(Taken other) {
            if (room < other.count) {
                memory = MemoryUtil.nmemRealloc(memory, (long) other.count * BYTES);
                room = other.count;
            }
            MemoryUtil.memCopy(other.memory, memory, (long) other.count * BYTES);
            count = other.count;
        }

        // viewed: the vertices are kept without the view's turn and take the frame's; otherwise they are drawn as written
        void drawInto(VertexConsumer buffer, float dx, float dy, float dz, boolean viewed) { replay(memory, count, buffer, dx, dy, dz, viewed); }

        static void replay(long memory, int count, VertexConsumer buffer, float dx, float dy, float dz, boolean viewed) {
            for (long at = memory, end = at + (long) count * BYTES; at < end; at += BYTES) {
                int color = MemoryUtil.memGetInt(at + 12L);
                int argb = color & 0xFF00FF00 | (color & 0xFF) << 16 | color >>> 16 & 0xFF;
                int overlay = MemoryUtil.memGetInt(at + 24L), light = MemoryUtil.memGetInt(at + 28L);
                float x = MemoryUtil.memGetFloat(at) + dx, y = MemoryUtil.memGetFloat(at + 4L) + dy, z = MemoryUtil.memGetFloat(at + 8L) + dz;
                float nx = MemoryUtil.memGetByte(at + 32L) / 127.0f, ny = MemoryUtil.memGetByte(at + 33L) / 127.0f, nz = MemoryUtil.memGetByte(at + 34L) / 127.0f;
                if (viewed) {
                    float px = VIEW.m00() * x + VIEW.m10() * y + VIEW.m20() * z + VIEW.m30(), py = VIEW.m01() * x + VIEW.m11() * y + VIEW.m21() * z + VIEW.m31();
                    z = VIEW.m02() * x + VIEW.m12() * y + VIEW.m22() * z + VIEW.m32();
                    x = px;
                    y = py;
                    float mx = TURN.m00() * nx + TURN.m10() * ny + TURN.m20() * nz, my = TURN.m01() * nx + TURN.m11() * ny + TURN.m21() * nz;
                    nz = TURN.m02() * nx + TURN.m12() * ny + TURN.m22() * nz;
                    nx = mx;
                    ny = my;
                }
                honeydusk.compat.VertexSink.add(buffer, x, y, z, argb, MemoryUtil.memGetFloat(at + 16L), MemoryUtil.memGetFloat(at + 20L), overlay, light, nx, ny, nz);
            }
        }
    }
}
