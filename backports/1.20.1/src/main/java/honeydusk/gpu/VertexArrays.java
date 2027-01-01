package honeydusk.gpu;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.blaze3d.vertex.VertexFormatElement;
import java.util.HashMap;
import java.util.Map;
import org.lwjgl.opengl.GL15;
import org.lwjgl.opengl.GL20;
import org.lwjgl.opengl.GL30;
import org.lwjgl.opengl.GL43;

// one vertex array for each vertex format. With ARB_vertex_attrib_binding the layout is set once and a buffer is put in
// with a single call; without it the attributes are pointed at the buffer again whenever it changes.
final class VertexArrays {
    private static final class Array {
        final int id;
        int buffer = -1;

        Array(int id) { this.id = id; }
    }

    private static final Map<VertexFormat, Array> ARRAYS = new HashMap<>();

    private VertexArrays() {}

    static void bind(VertexFormat format, GlBuffer buffer) {
        var array = ARRAYS.get(format);
        boolean separate = Gpu.caps().attribBinding;
        if (array == null) {
            array = new Array(GL30.glGenVertexArrays());
            GlStateManager._glBindVertexArray(array.id);
            if (separate) {
                var elements = format.getElements();
                for (int at = 0; at < elements.size(); at++) {
                    var element = elements.get(at);
                    // 1.20.1 counts the padding of a vertex as a part, with a place among the shader's inputs that nothing reads
                    if (element.getUsage() == VertexFormatElement.Usage.PADDING) continue;
                    GL20.glEnableVertexAttribArray(at);
                    int offset = honeydusk.compat.Formats.offsetAt(format, at);
                    switch (element.getUsage()) {
                        case POSITION, GENERIC -> {
                            if (element.getType() == VertexFormatElement.Type.FLOAT) GL43.glVertexAttribFormat(at, element.getCount(), element.getType().getGlType(), false, offset);
                            else GL43.glVertexAttribIFormat(at, element.getCount(), element.getType().getGlType(), offset);
                        }
                        case NORMAL, COLOR -> GL43.glVertexAttribFormat(at, element.getCount(), element.getType().getGlType(), true, offset);
                        case UV -> {
                            if (element.getType() == VertexFormatElement.Type.FLOAT) GL43.glVertexAttribFormat(at, element.getCount(), element.getType().getGlType(), false, offset);
                            else GL43.glVertexAttribIFormat(at, element.getCount(), element.getType().getGlType(), offset);
                        }
                        default -> {}
                    }
                    GL43.glVertexAttribBinding(at, 0);
                }
            }
            ARRAYS.put(format, array);
        } else {
            GlStateManager._glBindVertexArray(array.id);
        }
        if (array.buffer == buffer.handle) return;
        array.buffer = buffer.handle;
        if (separate) {
            GL43.glBindVertexBuffer(0, buffer.handle, 0L, format.getVertexSize());
            return;
        }
        GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, buffer.handle);
        var elements = format.getElements();
        for (int at = 0; at < elements.size(); at++) {
            var element = elements.get(at);
            if (element.getUsage() == VertexFormatElement.Usage.PADDING) continue;
            GL20.glEnableVertexAttribArray(at);
            element.setupBufferState(at, honeydusk.compat.Formats.offsetAt(format, at), format.getVertexSize());
        }
    }

    // a buffer went away; an array that still names its handle must point at it again before it is drawn with
    static void forget(GlBuffer buffer) {
        for (var array : ARRAYS.values()) if (array.buffer == buffer.handle) array.buffer = -1;
    }
}
