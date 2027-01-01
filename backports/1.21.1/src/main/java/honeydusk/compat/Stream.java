package honeydusk.compat;

import java.nio.ByteBuffer;
import java.util.ArrayDeque;
import org.lwjgl.opengl.GL15;
import org.lwjgl.opengl.GL30;
import org.lwjgl.opengl.GL31;
import org.lwjgl.opengl.GL32;
import org.lwjgl.opengl.GL44;
import org.lwjgl.system.MemoryUtil;

// The game of 1.21.1 draws creatures, items, particles and its screens from one buffer per vertex format, filled anew for
// every draw with glBufferData, and the driver waits on the card each time. Here those draws are written into buffers that
// stay mapped, one after another, and a fence at the end of each frame says when the card is done with its part: the way
// the game keeps its rings from 1.21.5 on, and what honeydusk.compat.Stream does in the 1.21.11 port.
public final class Stream {
    private static final Ring VERTICES = new Ring(8L << 20), INDICES = new Ring(2L << 20);
    // null until the first draw finds out whether buffers can stay mapped on this card
    private static Boolean usable;
    // -Dhoneydusk.stream=false keeps the game's own way, for comparing; switched while measuring (honeydusk.compat.Audit)
    public static boolean on = !"false".equals(System.getProperty("honeydusk.stream"));

    private Stream() {}

    public static boolean usable() {
        if (!on) return false;
        if (usable == null) usable = honeydusk.gpu.Gpu.caps().bufferStorage && VERTICES.open() && INDICES.open();
        return usable;
    }

    // where the vertices went, in bytes from the start of the vertex ring; -1 when they did not fit
    public static long vertices(ByteBuffer data, int stride) { return VERTICES.put(data, stride); }

    public static long indices(ByteBuffer data, int size) { return INDICES.put(data, size); }

    public static int vertexBuffer() { return VERTICES.handle; }

    public static int indexBuffer() { return INDICES.handle; }

    // counts up each time the vertex ring is made again, so what points into it knows to look again
    public static int vertexRing() { return VERTICES.generation; }

    // after each frame: what it streamed is free again once the card is past this point
    public static void frame() {
        if (usable != Boolean.TRUE) return;
        VERTICES.frame();
        INDICES.frame();
    }

    private static final class Ring {
        private long capacity;
        int handle, generation;
        private long address;
        // positions counted from the start without wrapping: all before freed may be written again
        private long written, freed, marked;
        private final ArrayDeque<Frame> frames = new ArrayDeque<>();

        private record Frame(long fence, long end) {}

        Ring(long capacity) { this.capacity = capacity; }

        boolean open() {
            int flags = GL30.GL_MAP_WRITE_BIT | GL44.GL_MAP_PERSISTENT_BIT | GL44.GL_MAP_COHERENT_BIT;
            handle = GL15.glGenBuffers();
            GL15.glBindBuffer(GL31.GL_COPY_WRITE_BUFFER, handle);
            GL44.nglBufferStorage(GL31.GL_COPY_WRITE_BUFFER, capacity, 0L, flags);
            address = GL30.nglMapBufferRange(GL31.GL_COPY_WRITE_BUFFER, 0L, capacity, flags);
            GL15.glBindBuffer(GL31.GL_COPY_WRITE_BUFFER, 0);
            generation++;
            if (address != 0L) return true;
            // without lasting maps every write would wait as before, so the game keeps its own way
            GL15.glDeleteBuffers(handle);
            handle = 0;
            return false;
        }

        long put(ByteBuffer data, int align) {
            int size = data.remaining();
            // a single draw bigger than a quarter of the ring goes the game's way, and the ring grows for the next frames
            if (size > capacity / 4) {
                grow(size);
                return -1L;
            }
            while (true) {
                long place = written % capacity;
                long start = (place + align - 1) / align * align;
                long skip = start + size > capacity ? capacity - place : start - place;
                if (start + size > capacity) start = 0L;
                long end = written + skip + size;
                if (end - freed <= capacity) {
                    MemoryUtil.memCopy(MemoryUtil.memAddress(data), address + start, size);
                    written = end;
                    return start;
                }
                if (frames.isEmpty()) {
                    // this frame alone fills the ring: the rest of it goes the game's way, and the ring grows after
                    grow(size);
                    return -1L;
                }
                release(frames.poll());
            }
        }

        private void release(Frame frame) {
            while (GL32.glClientWaitSync(frame.fence, GL32.GL_SYNC_FLUSH_COMMANDS_BIT, 1_000_000_000L) == GL32.GL_TIMEOUT_EXPIRED) Thread.onSpinWait();
            GL32.glDeleteSync(frame.fence);
            freed = frame.end;
        }

        private boolean growing;

        private void grow(int size) { growing = true; }

        void frame() {
            if (written != marked) {
                frames.add(new Frame(GL32.glFenceSync(GL32.GL_SYNC_GPU_COMMANDS_COMPLETE, 0), written));
                marked = written;
            }
            // a few frames in flight at most, like the game's own rings
            while (frames.size() > 4) release(frames.poll());
            if (!growing) return;
            growing = false;
            // a bigger ring, made between frames; the driver keeps the old one until the card is done with it
            while (!frames.isEmpty()) release(frames.poll());
            GL15.glBindBuffer(GL31.GL_COPY_WRITE_BUFFER, handle);
            GL15.glUnmapBuffer(GL31.GL_COPY_WRITE_BUFFER);
            GL15.glBindBuffer(GL31.GL_COPY_WRITE_BUFFER, 0);
            GL15.glDeleteBuffers(handle);
            capacity = Math.min(capacity * 2, 256L << 20);
            written = freed = marked = 0L;
            if (!open()) usable = false;
        }
    }
}
