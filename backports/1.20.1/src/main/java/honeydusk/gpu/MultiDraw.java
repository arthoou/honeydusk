package honeydusk.gpu;

import com.mojang.blaze3d.vertex.VertexFormat;
import honeydusk.render.SectionRuns;
import java.nio.IntBuffer;
import org.lwjgl.PointerBuffer;
import org.lwjgl.opengl.GL15;
import org.lwjgl.opengl.GL30;
import org.lwjgl.opengl.GL31;
import org.lwjgl.opengl.GL32;
import org.lwjgl.system.MemoryUtil;

// the runs of the land: the buffers of a group bound once, the place of a section once, a section's runs in one call
public final class MultiDraw implements SectionRuns.Walker {
    // each run drawn on its own when off, kept for measuring against
    public static boolean on = !"false".equals(System.getProperty("honeydusk.multidraw"));
    static final MultiDraw INSTANCE = new MultiDraw();

    private PointerBuffer offsets = MemoryUtil.memAllocPointer(64);
    private IntBuffer counts = MemoryUtil.memAllocInt(64), bases = MemoryUtil.memAllocInt(64);
    private int size;
    private VertexFormat format;
    private int mode, binding;
    private GpuBufferSlice[] places;
    private GpuBuffer sharedIndex, vertex, index;
    private VertexFormat.IndexType sharedType;
    private int glType, typeBytes, section;

    private MultiDraw() {}

    void begin(VertexFormat format, int mode, int binding, GpuBufferSlice[] places, GpuBuffer sharedIndex, VertexFormat.IndexType sharedType) {
        this.format = format;
        this.mode = mode;
        this.binding = binding;
        this.places = places;
        this.sharedIndex = sharedIndex;
        this.sharedType = sharedType == null ? VertexFormat.IndexType.SHORT : sharedType;
        vertex = index = null;
        section = Integer.MIN_VALUE;
        size = 0;
    }

    @Override
    public void group(GpuBuffer vertex, GpuBuffer index, VertexFormat.IndexType type) {
        flush();
        var used = type == null ? sharedType : type;
        var indices = index == null ? sharedIndex : index;
        if (vertex != this.vertex || indices != this.index) {
            VertexArrays.bind(format, (GlBuffer) vertex);
            GL15.glBindBuffer(GL15.GL_ELEMENT_ARRAY_BUFFER, ((GlBuffer) indices).handle);
            this.vertex = vertex;
            this.index = indices;
        }
        glType = used.asGLType;
        typeBytes = used.bytes;
    }

    @Override
    public void run(int firstIndex, int indexCount, int baseVertex, int section) {
        if (section != this.section) {
            flush();
            if (section >= 0 && binding >= 0) {
                var place = places[section];
                GL30.glBindBufferRange(GL31.GL_UNIFORM_BUFFER, binding, ((GlBuffer) place.buffer()).handle, place.offset(), place.length());
            }
            this.section = section;
        }
        if (size == counts.capacity()) grow();
        counts.put(size, indexCount);
        offsets.put(size, (long) firstIndex * typeBytes);
        bases.put(size, baseVertex);
        size++;
    }

    void end() {
        flush();
        places = null;
        vertex = index = sharedIndex = null;
    }

    private void flush() {
        if (size == 0) return;
        if (size == 1) GL32.glDrawElementsBaseVertex(mode, counts.get(0), glType, offsets.get(0), bases.get(0));
        else {
            counts.limit(size);
            bases.limit(size);
            offsets.limit(size);
            GL32.glMultiDrawElementsBaseVertex(mode, counts, glType, offsets, bases);
            counts.clear();
            bases.clear();
            offsets.clear();
        }
        size = 0;
    }

    private void grow() {
        int more = counts.capacity() * 2;
        counts = MemoryUtil.memRealloc(counts, more);
        bases = MemoryUtil.memRealloc(bases, more);
        offsets = MemoryUtil.memRealloc(offsets, more);
    }
}
