package honeydusk.compat;

import com.mojang.blaze3d.buffers.GpuBuffer;
import com.mojang.blaze3d.buffers.GpuFence;
import com.mojang.blaze3d.opengl.GlBuffer;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.VertexFormat;
import honeydusk.mixin.GlBufferAccess;
import java.nio.ByteBuffer;
import java.util.ArrayDeque;
import org.lwjgl.system.MemoryUtil;

// What is drawn as it comes (entities, items, block entities, outlines) goes to the card through one buffer per vertex format
// in 1.21.11, written again for every draw: with the card still drawing from it the driver has to wait, and with many
// small draws a frame that waiting is most of the frame. Here those draws stream through rings instead, as the game does
// from 26.1 on: each draw takes the next free stretch of a mapped buffer, and a stretch is used again only after the card
// is known to be past the frame that drew from it.
public final class Stream {
    private static final Ring VERTICES = new Ring("Honeydusk streamed vertices", GpuBuffer.USAGE_VERTEX | GpuBuffer.USAGE_MAP_WRITE, 8L << 20);
    private static final Ring INDICES = new Ring("Honeydusk streamed indices", GpuBuffer.USAGE_INDEX | GpuBuffer.USAGE_MAP_WRITE, 2L << 20);
    // null until the first draw finds out whether buffers can stay mapped on this card
    private static Boolean usable;
    // switched off and on while measuring (honeydusk.compat.Audit)
    public static boolean on = true;
    private static int baseVertex;
    private static long indexOffset;

    private Stream() {}

    private static boolean usable() {
        // -Dhoneydusk.stream=false keeps the game's own way, for comparing
        if (usable == null) usable = !"false".equals(System.getProperty("honeydusk.stream")) && VERTICES.open() && INDICES.open();
        return usable;
    }

    // at the start of each immediate draw
    public static void begin() {
        baseVertex = 0;
        indexOffset = 0L;
    }

    public static GpuBuffer vertices(VertexFormat format, ByteBuffer data, java.util.function.Function<ByteBuffer, GpuBuffer> plain) {
        if (!on || !usable() || !data.hasRemaining()) return plain.apply(data);
        int stride = format.getVertexSize();
        long at = VERTICES.put(data, stride);
        baseVertex = (int) (at / stride);
        return VERTICES.buffer;
    }

    public static GpuBuffer indices(ByteBuffer data, java.util.function.Function<ByteBuffer, GpuBuffer> plain) {
        if (!on || !usable() || !data.hasRemaining()) return plain.apply(data);
        indexOffset = INDICES.put(data, 4);
        return INDICES.buffer;
    }

    public static int baseVertex() { return baseVertex; }

    public static int firstIndex(VertexFormat.IndexType type) { return (int) (indexOffset / type.bytes); }

    // after each frame: what it streamed is free again once the card is past this point
    public static void frame() {
        if (usable != Boolean.TRUE) return;
        VERTICES.frame();
        INDICES.frame();
    }

    private static final class Ring {
        private final String label;
        private final int usage;
        private long capacity;
        GpuBuffer buffer;
        // positions counted from the start without wrapping: all before freed may be written again
        private long written, freed, marked;
        private final ArrayDeque<Frame> frames = new ArrayDeque<>();

        private record Frame(GpuFence fence, long end) {}

        Ring(String label, int usage, long capacity) {
            this.label = label;
            this.usage = usage;
            this.capacity = capacity;
        }

        boolean open() {
            buffer = RenderSystem.getDevice().createBuffer(() -> label, usage, capacity);
            if (((GlBufferAccess) (GlBuffer) buffer).honeydusk$persistent() != null) return true;
            // without lasting maps every write would wait as before, so the game keeps its own way
            buffer.close();
            buffer = null;
            return false;
        }

        long put(ByteBuffer data, int align) {
            int size = data.remaining();
            while (true) {
                long place = written % capacity;
                long start = (place + align - 1) / align * align;
                long skip = start + size > capacity ? capacity - place : start - place;
                if (start + size > capacity) start = 0L;
                long end = written + skip + size;
                if (end - freed <= capacity) {
                    try (var view = RenderSystem.getDevice().createCommandEncoder().mapBuffer(buffer.slice(start, size), false, true)) {
                        MemoryUtil.memCopy(MemoryUtil.memAddress(data), MemoryUtil.memAddress(view.data()), size);
                    }
                    written = end;
                    return start;
                }
                if (frames.isEmpty()) grow(size);
                else release(frames.poll());
            }
        }

        private void release(Frame frame) {
            while (!frame.fence.awaitCompletion(1_000_000_000L)) Thread.onSpinWait();
            frame.fence.close();
            freed = frame.end;
        }

        // one frame alone wants more than the ring holds: a bigger ring, the old one goes once the card is done with it
        private void grow(int size) {
            long more = capacity * 2;
            while (more < size * 4L) more *= 2;
            buffer.close();
            for (var frame : frames) frame.fence.close();
            frames.clear();
            capacity = more;
            buffer = RenderSystem.getDevice().createBuffer(() -> label, usage, capacity);
            written = freed = marked = 0L;
        }

        void frame() {
            if (written == marked) return;
            frames.add(new Frame(RenderSystem.getDevice().createCommandEncoder().createFence(), written));
            marked = written;
            // a few frames in flight at most, like the game's own rings
            while (frames.size() > 4) release(frames.poll());
        }
    }
}
