package honeydusk.gpu;

import java.nio.ByteBuffer;

// A buffer on the card, as Honeydusk asks for one from 1.21.5 on. 1.21.1 has nothing of the kind, so honeydusk.gpu keeps
// its own small layer over OpenGL with the same shape, and the rest of Honeydusk is written against that.
public abstract class GpuBuffer implements AutoCloseable {
    public static final int USAGE_MAP_READ = 1;
    public static final int USAGE_MAP_WRITE = 2;
    public static final int USAGE_HINT_CLIENT_STORAGE = 4;
    public static final int USAGE_COPY_DST = 8;
    public static final int USAGE_COPY_SRC = 16;
    public static final int USAGE_VERTEX = 32;
    public static final int USAGE_INDEX = 64;
    public static final int USAGE_UNIFORM = 128;
    public static final int USAGE_UNIFORM_TEXEL_BUFFER = 256;

    private final int usage;
    private final long size;

    protected GpuBuffer(int usage, long size) {
        this.usage = usage;
        this.size = size;
    }

    public long size() { return size; }

    public int usage() { return usage; }

    public abstract boolean isClosed();

    @Override public abstract void close();

    public GpuBufferSlice slice(long offset, long length) {
        if (offset < 0 || length < 0 || offset + length > size) throw new IllegalArgumentException("slice " + offset + "+" + length + " of " + size);
        return new GpuBufferSlice(this, offset, length);
    }

    public GpuBufferSlice slice() { return new GpuBufferSlice(this, 0L, size); }

    public interface MappedView extends AutoCloseable {
        ByteBuffer data();

        @Override void close();
    }
}
