package honeydusk.mixin;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.VertexBuffer;
import com.mojang.blaze3d.vertex.VertexFormat;
import honeydusk.compat.Immediate;
import honeydusk.compat.Stream;
import org.lwjgl.opengl.GL15;
import org.lwjgl.opengl.GL32;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// An immediate draw's vertices and indices go to the streaming rings (honeydusk.compat.Stream) in place of glBufferData;
// the draw then names where they begin. What is drawn is the same, byte for byte.
@Mixin(VertexBuffer.class)
abstract class StreamUploadMixin implements Immediate {
    @Shadow private int arrayObjectId;
    @Shadow private VertexFormat format;
    @Shadow private RenderSystem.AutoStorageIndexBuffer sequentialIndices;
    @Shadow private VertexFormat.IndexType indexType;
    @Shadow private int indexCount;
    @Shadow private VertexFormat.Mode mode;
    @Unique private boolean honeydusk$immediate, honeydusk$streamed, honeydusk$ringIndices;
    // the vertex ring this buffer's vertex array reads from, -1 while it reads from the buffer's own
    @Unique private int honeydusk$ring = -1;
    @Unique private int honeydusk$baseVertex;
    @Unique private long honeydusk$indexOffset;

    @Override public void honeydusk$immediate() { honeydusk$immediate = true; }

    @Inject(require = 1, method = "upload", at = @At("HEAD"), cancellable = true)
    private void honeydusk$stream(BufferBuilder.RenderedBuffer data, CallbackInfo info) {
        honeydusk$streamed = false;
        if (!honeydusk$immediate || arrayObjectId == -1 || !Stream.usable()) {
            honeydusk$plain();
            return;
        }
        var state = data.drawState();
        // a buffer of new indices alone keeps the vertices it had; the game's own way handles it
        if (state.indexOnly()) {
            honeydusk$plain();
            return;
        }
        var vertices = data.vertexBuffer();
        int stride = state.format().getVertexSize();
        long at = vertices == null || stride == 0 ? -1L : Stream.vertices(vertices, stride);
        // 1.20.1 hands an empty slice where the indices run in order, not none
        var indices = state.sequentialIndex() ? null : data.indexBuffer();
        long indexAt = indices == null ? 0L : at < 0L ? -1L : Stream.indices(indices, state.indexType().bytes);
        if (at < 0L || indexAt < 0L) {
            honeydusk$plain();
            return;
        }
        try {
            // the game bound this buffer's vertex array just before; it is pointed at the ring once for each ring
            if (honeydusk$ring != Stream.vertexRing() || !state.format().equals(format)) {
                if (format != null) format.clearBufferState();
                GlStateManager._glBindBuffer(GL15.GL_ARRAY_BUFFER, Stream.vertexBuffer());
                state.format().setupBufferState();
                format = state.format();
                honeydusk$ring = Stream.vertexRing();
            }
            honeydusk$baseVertex = (int) (at / stride);
            if (indices != null) {
                GlStateManager._glBindBuffer(GL15.GL_ELEMENT_ARRAY_BUFFER, Stream.indexBuffer());
                honeydusk$ringIndices = true;
                sequentialIndices = null;
                honeydusk$indexOffset = indexAt;
            } else {
                var sequential = RenderSystem.getSequentialBuffer(state.mode());
                if (honeydusk$ringIndices || sequential != sequentialIndices || !sequential.hasStorage(state.indexCount())) sequential.bind(state.indexCount());
                honeydusk$ringIndices = false;
                sequentialIndices = sequential;
                honeydusk$indexOffset = 0L;
            }
            indexCount = state.indexCount();
            indexType = state.indexType();
            mode = state.mode();
            honeydusk$streamed = true;
        } finally {
            data.release();
        }
        info.cancel();
    }

    // the game's own way from here: the vertex array is pointed back at the buffer's own storage and the indices bound anew
    @Unique
    private void honeydusk$plain() {
        if (honeydusk$ring != -1) {
            format = null;
            honeydusk$ring = -1;
        }
        if (honeydusk$ringIndices) {
            sequentialIndices = null;
            honeydusk$ringIndices = false;
        }
    }

    @Inject(require = 1, method = "draw", at = @At("HEAD"), cancellable = true)
    private void honeydusk$draw(CallbackInfo info) {
        if (!honeydusk$streamed) return;
        var type = sequentialIndices != null ? sequentialIndices.type() : indexType;
        GL32.glDrawElementsBaseVertex(mode.asGLMode, indexCount, type.asGLType, honeydusk$indexOffset, honeydusk$baseVertex);
        info.cancel();
    }
}
