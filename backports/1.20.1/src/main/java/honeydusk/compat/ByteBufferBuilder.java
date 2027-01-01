package honeydusk.compat;

import com.mojang.blaze3d.vertex.BufferBuilder;

// 1.21 writes vertices into memory of its own, a ByteBufferBuilder, that any number of builders can fill in turn.
// 1.20.1's BufferBuilder owns its memory, so this keeps one of those to be filled the same way.
public final class ByteBufferBuilder implements AutoCloseable {
    final BufferBuilder builder;

    public ByteBufferBuilder(int size) { builder = new BufferBuilder(Math.max(64, size / 6 + 1)); }

    // 1.20.1 has no way to free a builder's memory; it is kept for the next build
    @Override public void close() {
        if (builder.building()) ((honeydusk.mixin.BufferBuilderAccess) builder).honeydusk$reset();
        builder.discard();
    }
}
