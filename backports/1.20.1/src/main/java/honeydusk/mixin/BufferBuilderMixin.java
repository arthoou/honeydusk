package honeydusk.mixin;

import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.VertexFormat;
import honeydusk.render.CubeVertices;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import org.lwjgl.system.MemoryUtil;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

// room for whole vertices at once, written straight into the builder's memory. 1.20.1's builder keeps one buffer of its own
// and counts its place in bytes, where 1.21.1 reserves memory from a ByteBufferBuilder.
@Mixin(BufferBuilder.class)
abstract class BufferBuilderMixin implements CubeVertices {
    @Shadow private ByteBuffer buffer;
    @Shadow private int nextElementByte;
    @Shadow private int vertices;
    @Shadow private int elementIndex;
    @Shadow private boolean fastFormat;
    @Shadow private boolean fullFormat;
    @Shadow private boolean building;
    @Shadow private VertexFormat format;
    @Shadow private VertexFormat.Mode mode;

    @Shadow private void ensureCapacity(int bytes) { throw new AssertionError(); }

    private long honeydusk$take(int bytes, int count) {
        // room for one more, as the game keeps after each vertex
        ensureCapacity(bytes * (count + 1));
        long first = MemoryUtil.memAddress(buffer) + nextElementByte;
        nextElementByte += bytes * count;
        vertices += count;
        return first;
    }

    private boolean honeydusk$open(int bytes) {
        return building && elementIndex == 0 && format.getVertexSize() == bytes && mode != VertexFormat.Mode.LINES && mode != VertexFormat.Mode.LINE_STRIP
                && vertices < 0xFFFFFF && ByteOrder.nativeOrder() == ByteOrder.LITTLE_ENDIAN;
    }

    @Override
    public long honeydusk$reserve(int count) {
        return fullFormat && honeydusk$open(VERTEX_BYTES) ? honeydusk$take(VERTEX_BYTES, count) : 0L;
    }

    @Override
    public long honeydusk$reserveBlock(int count) {
        return fastFormat && !fullFormat && honeydusk$open(BLOCK_VERTEX_BYTES) ? honeydusk$take(BLOCK_VERTEX_BYTES, count) : 0L;
    }
}
