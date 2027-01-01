package honeydusk.gpu;

import java.nio.ByteBuffer;
import java.util.ArrayDeque;
import org.lwjgl.system.MemoryUtil;

// A ring of a mapped buffer for what is written anew every frame (uniforms, streamed vertices). A stretch is written again
// only once the card is past the frame that read from it; a frame that wants more than the ring holds gets a bigger ring.
final class FrameRing {
    private final String label;
    private final int usage;
    private long capacity;
    GlBuffer buffer;
    private long written, freed, marked;
    private final ArrayDeque<GlBuffer> retired = new ArrayDeque<>();
    private final ArrayDeque<Frame> frames = new ArrayDeque<>();

    private record Frame(GpuFence fence, long end) {}

    FrameRing(String label, int usage, long capacity) {
        this.label = label;
        this.usage = usage | GpuBuffer.USAGE_MAP_WRITE | GpuBuffer.USAGE_COPY_DST;
        this.capacity = capacity;
    }

    private void open() {
        if (buffer == null) buffer = new GlBuffer(() -> label, usage, capacity, null);
    }

    // the place the bytes were written at
    long put(ByteBuffer data, int align) {
        open();
        int size = data.remaining();
        while (true) {
            long place = written % capacity;
            long start = (place + align - 1) / align * align;
            long skip = start + size > capacity ? capacity - place : start - place;
            if (start + size > capacity) start = 0L;
            long end = written + skip + size;
            if (end - freed <= capacity) {
                if (buffer.persistent != null) {
                    MemoryUtil.memCopy(MemoryUtil.memAddress(data), MemoryUtil.memAddress(buffer.persistent) + start, size);
                    buffer.flush(start, size);
                } else {
                    buffer.write(start, data);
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

    private void grow(int size) {
        long more = capacity * 2;
        while (more < size * 4L) more *= 2;
        // Slices already issued to this frame can still be used by later passes.
        retired.add(buffer);
        for (var frame : frames) frame.fence.close();
        frames.clear();
        capacity = more;
        buffer = new GlBuffer(() -> label, usage, capacity, null);
        written = freed = marked = 0L;
    }

    void frame() {
        while (!retired.isEmpty()) retired.remove().close();
        if (written == marked) return;
        frames.add(new Frame(new GlFence(), written));
        marked = written;
        while (frames.size() > 4) release(frames.poll());
    }
}
