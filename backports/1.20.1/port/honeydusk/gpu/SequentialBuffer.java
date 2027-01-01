package honeydusk.gpu;

import com.mojang.blaze3d.vertex.VertexFormat;
import java.nio.ByteBuffer;
import org.lwjgl.system.MemoryUtil;

// indices that draw quads (or lines, or triangles) one after another, grown as more are asked for
public final class SequentialBuffer {
    private final VertexFormat.Mode mode;
    private GlBuffer buffer;
    private int count;
    private VertexFormat.IndexType type = VertexFormat.IndexType.SHORT;

    SequentialBuffer(VertexFormat.Mode mode) { this.mode = mode; }

    public VertexFormat.IndexType type() { return type; }

    public GpuBuffer getBuffer(int needed) {
        if (buffer != null && needed <= count) return buffer;
        int indices = Math.max(needed, Math.max(count * 2, 6 * 1024));
        // whole primitives only
        int per = mode == VertexFormat.Mode.QUADS ? 6 : mode == VertexFormat.Mode.LINES ? 6 : 3;
        indices = (indices + per - 1) / per * per;
        int vertices = mode == VertexFormat.Mode.QUADS || mode == VertexFormat.Mode.LINES ? indices / 6 * 4 : indices;
        type = vertices > 65535 ? VertexFormat.IndexType.INT : VertexFormat.IndexType.SHORT;
        ByteBuffer data = MemoryUtil.memAlloc(indices * type.bytes);
        try {
            for (int at = 0, vertex = 0; at < indices; ) {
                if (mode == VertexFormat.Mode.QUADS || mode == VertexFormat.Mode.LINES) {
                    // two triangles of a quad: 0 1 2, 2 3 0
                    int[] quad = {vertex, vertex + 1, vertex + 2, vertex + 2, vertex + 3, vertex};
                    for (int each : quad) put(data, each);
                    at += 6;
                    vertex += 4;
                } else {
                    put(data, vertex++);
                    at++;
                }
            }
            data.flip();
            if (buffer != null) buffer.close();
            buffer = new GlBuffer(() -> "Honeydusk sequential indices " + mode, GpuBuffer.USAGE_INDEX, data.remaining(), data);
            count = indices;
        } finally {
            MemoryUtil.memFree(data);
        }
        return buffer;
    }

    private void put(ByteBuffer data, int index) {
        if (type == VertexFormat.IndexType.INT) data.putInt(index);
        else data.putShort((short) index);
    }
}
