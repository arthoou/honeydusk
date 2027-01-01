package honeydusk.compat;

import com.mojang.blaze3d.buffers.GpuBuffer;
import com.mojang.blaze3d.buffers.GpuBufferSlice;
import com.mojang.blaze3d.opengl.GlBuffer;
import com.mojang.blaze3d.opengl.GlConst;
import com.mojang.blaze3d.opengl.GlStateManager;
import com.mojang.blaze3d.opengl.VertexArrayCache;
import com.mojang.blaze3d.vertex.VertexFormat;
import honeydusk.mixin.GlBufferAccess;
import honeydusk.render.SectionRuns;
import java.nio.IntBuffer;
import org.lwjgl.PointerBuffer;
import org.lwjgl.opengl.GL15;
import org.lwjgl.opengl.GL31;
import org.lwjgl.opengl.GL32;
import org.lwjgl.system.MemoryUtil;

// Draws the runs of the land the way 26.1 hands them to the card, only cheaper for the older encoder: the buffers of a group
// are bound once, the place of a section once, and all the runs of one section go to the card in a single multi draw.
public final class MultiDraw implements SectionRuns.Walker {
    public static final MultiDraw INSTANCE = new MultiDraw();
    // switched off and on while measuring (honeydusk.compat.Audit): off, every run is drawn on its own
    public static boolean on = true;

    private PointerBuffer offsets = MemoryUtil.memAllocPointer(64);
    private IntBuffer counts = MemoryUtil.memAllocInt(64), bases = MemoryUtil.memAllocInt(64);
    private int size;

    private VertexArrayCache arrays;
    private VertexFormat format;
    private int mode, binding;
    private GpuBufferSlice[] places;
    private GpuBuffer sharedIndex;
    private VertexFormat.IndexType sharedType;

    private GpuBuffer vertex, index;
    private int glType, typeBytes;
    private int section;

    private MultiDraw() {}

    public void begin(VertexArrayCache arrays, VertexFormat format, VertexFormat.Mode mode, int binding, GpuBufferSlice[] places,
                      GpuBuffer sharedIndex, VertexFormat.IndexType sharedType) {
        this.arrays = arrays;
        this.format = format;
        this.mode = GlConst.toGl(mode);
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
        // binding the array again also puts back its index buffer, so both go together
        if (vertex != this.vertex || indices != this.index) {
            arrays.bindVertexArray(format, (GlBuffer) vertex);
            GlStateManager._glBindBuffer(GL15.GL_ELEMENT_ARRAY_BUFFER, ((GlBufferAccess) (GlBuffer) indices).honeydusk$handle());
            this.vertex = vertex;
            this.index = indices;
        }
        glType = GlConst.toGl(used);
        typeBytes = used.bytes;
    }

    @Override
    public void run(int firstIndex, int indexCount, int baseVertex, int section) {
        if (section != this.section) {
            flush();
            if (section >= 0 && binding >= 0) {
                var place = places[section];
                GL31.glBindBufferRange(GL31.GL_UNIFORM_BUFFER, binding, ((GlBufferAccess) (GlBuffer) place.buffer()).honeydusk$handle(), place.offset(), place.length());
            }
            this.section = section;
        }
        if (size == counts.capacity()) grow();
        counts.put(size, indexCount);
        offsets.put(size, (long) firstIndex * typeBytes);
        bases.put(size, baseVertex);
        size++;
    }

    public void end() {
        flush();
        places = null;
        vertex = index = sharedIndex = null;
    }

    private void flush() {
        if (size == 0) return;
        if (size == 1) {
            GL32.glDrawElementsBaseVertex(mode, counts.get(0), glType, offsets.get(0), bases.get(0));
        } else {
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
