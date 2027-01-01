package honeydusk.gpu;

import java.nio.ByteBuffer;
import java.util.function.Supplier;
import org.lwjgl.opengl.GL15;
import org.lwjgl.opengl.GL30;
import org.lwjgl.opengl.GL31;
import org.lwjgl.opengl.GL44;
import org.lwjgl.system.MemoryUtil;

// a buffer of honeydusk.gpu: immutable storage where the driver has it (kept mapped when it is written from the CPU),
// plain storage elsewhere; it is filled through the copy target so the bindings the game relies on stay as they were
public final class GlBuffer extends GpuBuffer {
    final int handle;
    final Supplier<String> label;
    // the lasting map of a buffer written from the CPU, or null
    final ByteBuffer persistent;
    private boolean closed;

    GlBuffer(Supplier<String> label, int usage, long size, ByteBuffer data) {
        super(usage, size);
        this.label = label;
        handle = GL15.glGenBuffers();
        GL15.glBindBuffer(GL31.GL_COPY_WRITE_BUFFER, handle);
        ByteBuffer mapped = null;
        if (Gpu.caps().bufferStorage) {
            int flags = GL44.GL_DYNAMIC_STORAGE_BIT;
            if ((usage & USAGE_MAP_READ) != 0) flags |= GL30.GL_MAP_READ_BIT | GL44.GL_MAP_PERSISTENT_BIT;
            if ((usage & USAGE_MAP_WRITE) != 0) flags |= GL30.GL_MAP_WRITE_BIT | GL44.GL_MAP_PERSISTENT_BIT;
            if ((usage & USAGE_HINT_CLIENT_STORAGE) != 0) flags |= GL44.GL_CLIENT_STORAGE_BIT;
            if (data != null) GL44.glBufferStorage(GL31.GL_COPY_WRITE_BUFFER, data, flags);
            else GL44.nglBufferStorage(GL31.GL_COPY_WRITE_BUFFER, size, 0L, flags);
            if ((flags & GL44.GL_MAP_PERSISTENT_BIT) != 0) {
                int access = GL44.GL_MAP_PERSISTENT_BIT;
                if ((usage & USAGE_MAP_READ) != 0) access |= GL30.GL_MAP_READ_BIT;
                if ((usage & USAGE_MAP_WRITE) != 0) access |= GL30.GL_MAP_WRITE_BIT | GL30.GL_MAP_FLUSH_EXPLICIT_BIT;
                mapped = GL30.glMapBufferRange(GL31.GL_COPY_WRITE_BUFFER, 0L, size, access);
                if (mapped == null) throw new IllegalStateException("could not keep " + label.get() + " mapped");
            }
        } else {
            int hint = (usage & USAGE_MAP_WRITE) != 0 || (usage & USAGE_COPY_DST) != 0 ? GL15.GL_DYNAMIC_DRAW : GL15.GL_STATIC_DRAW;
            if (data != null) GL15.glBufferData(GL31.GL_COPY_WRITE_BUFFER, data, hint);
            else GL15.glBufferData(GL31.GL_COPY_WRITE_BUFFER, size, hint);
        }
        // nothing of the game binds the copy targets, so they are left empty without asking the driver what they held
        GL15.glBindBuffer(GL31.GL_COPY_WRITE_BUFFER, 0);
        persistent = mapped;
        Gpu.label(org.lwjgl.opengl.KHRDebug.GL_BUFFER, handle, label);
    }

    public int handle() { return handle; }

    @Override public boolean isClosed() { return closed; }

    @Override
    public void close() {
        if (closed) return;
        closed = true;
        if (persistent != null) {
                GL15.glBindBuffer(GL31.GL_COPY_WRITE_BUFFER, handle);
            GL15.glUnmapBuffer(GL31.GL_COPY_WRITE_BUFFER);
            GL15.glBindBuffer(GL31.GL_COPY_WRITE_BUFFER, 0);
        }
        GL15.glDeleteBuffers(handle);
        VertexArrays.forget(this);
        Gpu.forgetTexels(this);
    }

    // writes bytes at an offset: through the lasting map when there is one, else through glBufferSubData
    void write(long offset, ByteBuffer data) {
        int size = data.remaining();
        if (persistent != null) {
            MemoryUtil.memCopy(MemoryUtil.memAddress(data), MemoryUtil.memAddress(persistent) + offset, size);
            flush(offset, size);
            return;
        }
        // nothing of the game's binds the copy target, so it is left empty after, without asking the driver what it held
        if (Gpu.caps().directAccess) {
            org.lwjgl.opengl.GL45.nglNamedBufferSubData(handle, offset, size, MemoryUtil.memAddress(data));
            return;
        }
        GL15.glBindBuffer(GL31.GL_COPY_WRITE_BUFFER, handle);
        GL15.nglBufferSubData(GL31.GL_COPY_WRITE_BUFFER, offset, size, MemoryUtil.memAddress(data));
        GL15.glBindBuffer(GL31.GL_COPY_WRITE_BUFFER, 0);
    }

    void flush(long offset, long size) {
        if ((usage() & USAGE_MAP_WRITE) == 0) return;
        if (Gpu.caps().directAccess) {
            org.lwjgl.opengl.GL45.glFlushMappedNamedBufferRange(handle, offset, size);
            return;
        }
        GL15.glBindBuffer(GL31.GL_COPY_WRITE_BUFFER, handle);
        GL30.glFlushMappedBufferRange(GL31.GL_COPY_WRITE_BUFFER, offset, size);
        GL15.glBindBuffer(GL31.GL_COPY_WRITE_BUFFER, 0);
    }
}
