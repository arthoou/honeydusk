package honeydusk.gpu;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.platform.NativeImage;
import java.nio.ByteBuffer;
import java.util.OptionalDouble;
import java.util.OptionalInt;
import java.util.function.Supplier;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL15;
import org.lwjgl.opengl.GL30;
import org.lwjgl.opengl.GL31;
import org.lwjgl.opengl.GL43;
import org.lwjgl.system.MemoryUtil;

final class GlCommandEncoder implements CommandEncoder {
    private GlRenderPass open;

    @Override
    public RenderPass createRenderPass(Supplier<String> label, GpuTextureView color, OptionalInt clearColor) {
        return createRenderPass(label, color, clearColor, null, OptionalDouble.empty());
    }

    @Override
    public RenderPass createRenderPass(Supplier<String> label, GpuTextureView color, OptionalInt clearColor, GpuTextureView depth, OptionalDouble clearDepth) {
        if (open != null) throw new IllegalStateException("a pass is open already");
        open = new GlRenderPass(this, color, depth);
        int mask = 0;
        if (clearColor.isPresent() && color != null) {
            int argb = clearColor.getAsInt();
            GL11.glClearColor((argb >> 16 & 255) / 255.0f, (argb >> 8 & 255) / 255.0f, (argb & 255) / 255.0f, (argb >>> 24) / 255.0f);
            mask |= GL11.GL_COLOR_BUFFER_BIT;
        }
        if (clearDepth.isPresent() && depth != null) {
            GlStateManager._disableScissorTest();
            GlStateManager._depthMask(true);
            // Sun maps clear to zero. Keep Minecraft's depth clear value untouched.
            try (var stack = org.lwjgl.system.MemoryStack.stackPush()) {
                GL30.glClearBufferfv(GL11.GL_DEPTH, 0, stack.floats((float) clearDepth.getAsDouble()));
            }
        }
        if (mask != 0) {
            GlStateManager._disableScissorTest();
            GlStateManager._colorMask(true, true, true, true);
            GL11.glClear(mask);
        }
        open.pushDebugGroup(label);
        return open;
    }

    void closed(GlRenderPass pass) {
        if (open == pass) {
            pass.popDebugGroup();
            open = null;
        }
    }

    private void clear(GpuTexture color, int argb, GpuTexture depth, double clearDepth, boolean clearColour, boolean clearDepthToo) {
        int previous = GL11.glGetInteger(GL30.GL_DRAW_FRAMEBUFFER_BINDING);
        GlStateManager._glBindFramebuffer(GL30.GL_FRAMEBUFFER, Framebuffers.of(color == null ? null : Gpu.view(color), depth == null ? null : Gpu.view(depth)));
        int mask = 0;
        if (clearColour) {
            GL11.glClearColor((argb >> 16 & 255) / 255.0f, (argb >> 8 & 255) / 255.0f, (argb & 255) / 255.0f, (argb >>> 24) / 255.0f);
            GlStateManager._colorMask(true, true, true, true);
            mask |= GL11.GL_COLOR_BUFFER_BIT;
        }
        if (clearDepthToo) {
            GL11.glClearDepth(clearDepth);
            GlStateManager._depthMask(true);
            mask |= GL11.GL_DEPTH_BUFFER_BIT;
        }
        GlStateManager._disableScissorTest();
        GL11.glClear(mask);
        GlStateManager._glBindFramebuffer(GL30.GL_FRAMEBUFFER, previous);
    }

    @Override public void clearColorTexture(GpuTexture texture, int argb) { clear(texture, argb, null, 0.0, true, false); }

    @Override public void clearColorAndDepthTextures(GpuTexture color, int argb, GpuTexture depth, double clearDepth) { clear(color, argb, depth, clearDepth, true, true); }

    @Override public void clearDepthTexture(GpuTexture texture, double clearDepth) { clear(null, 0, texture, clearDepth, false, true); }

    @Override
    public void writeToBuffer(GpuBufferSlice slice, ByteBuffer data) {
        if (data.remaining() > slice.length()) throw new IllegalArgumentException("writing " + data.remaining() + " bytes into " + slice.length());
        ((GlBuffer) slice.buffer()).write(slice.offset(), data);
    }

    @Override public GpuBuffer.MappedView mapBuffer(GpuBuffer buffer, boolean read, boolean write) { return mapBuffer(buffer.slice(), read, write); }

    @Override
    public GpuBuffer.MappedView mapBuffer(GpuBufferSlice slice, boolean read, boolean write) {
        var buffer = (GlBuffer) slice.buffer();
        if (buffer.persistent != null) {
            var data = MemoryUtil.memSlice(buffer.persistent, (int) slice.offset(), (int) slice.length());
            return new GpuBuffer.MappedView() {
                @Override public ByteBuffer data() { return data; }

                @Override public void close() { if (write) buffer.flush(slice.offset(), slice.length()); }
            };
        }
        int access = (read ? GL30.GL_MAP_READ_BIT : 0) | (write ? GL30.GL_MAP_WRITE_BIT : 0);
        int previous = GL11.glGetInteger(GL31.GL_COPY_WRITE_BUFFER);
        GL15.glBindBuffer(GL31.GL_COPY_WRITE_BUFFER, buffer.handle);
        var data = GL30.glMapBufferRange(GL31.GL_COPY_WRITE_BUFFER, slice.offset(), slice.length(), access);
        GL15.glBindBuffer(GL31.GL_COPY_WRITE_BUFFER, previous);
        if (data == null) throw new IllegalStateException("could not map " + buffer.label.get());
        return new GpuBuffer.MappedView() {
            @Override public ByteBuffer data() { return data; }

            @Override
            public void close() {
                int before = GL11.glGetInteger(GL31.GL_COPY_WRITE_BUFFER);
                GL15.glBindBuffer(GL31.GL_COPY_WRITE_BUFFER, buffer.handle);
                GL15.glUnmapBuffer(GL31.GL_COPY_WRITE_BUFFER);
                GL15.glBindBuffer(GL31.GL_COPY_WRITE_BUFFER, before);
            }
        };
    }

    @Override
    public void copyToBuffer(GpuBufferSlice from, GpuBufferSlice to) {
        int read = GL11.glGetInteger(GL31.GL_COPY_READ_BUFFER), write = GL11.glGetInteger(GL31.GL_COPY_WRITE_BUFFER);
        GL15.glBindBuffer(GL31.GL_COPY_READ_BUFFER, ((GlBuffer) from.buffer()).handle);
        GL15.glBindBuffer(GL31.GL_COPY_WRITE_BUFFER, ((GlBuffer) to.buffer()).handle);
        GL31.glCopyBufferSubData(GL31.GL_COPY_READ_BUFFER, GL31.GL_COPY_WRITE_BUFFER, from.offset(), to.offset(), Math.min(from.length(), to.length()));
        GL15.glBindBuffer(GL31.GL_COPY_READ_BUFFER, read);
        GL15.glBindBuffer(GL31.GL_COPY_WRITE_BUFFER, write);
    }

    @Override
    public void writeToTexture(GpuTexture texture, NativeImage image) {
        writeToTexture(texture, image, 0, 0, 0, 0, image.getWidth(), image.getHeight(), 0, 0);
    }

    @Override
    public void writeToTexture(GpuTexture texture, NativeImage image, int mip, int layer, int x, int y, int width, int height, int fromX, int fromY) {
        int previous = GL11.glGetInteger(GL11.GL_TEXTURE_BINDING_2D);
        GlStateManager._bindTexture(((GlTexture) texture).id);
        image.upload(mip, x, y, fromX, fromY, width, height, false, false);
        GlStateManager._bindTexture(previous);
    }

    @Override
    public void writeToTexture(GpuTexture texture, ByteBuffer data, NativeImage.Format format, int mip, int layer, int x, int y, int width, int height) {
        int previous = GL11.glGetInteger(GL11.GL_TEXTURE_BINDING_2D);
        GlStateManager._bindTexture(((GlTexture) texture).id);
        GlStateManager._pixelStore(GL11.GL_UNPACK_ROW_LENGTH, width);
        GlStateManager._pixelStore(GL11.GL_UNPACK_SKIP_PIXELS, 0);
        GlStateManager._pixelStore(GL11.GL_UNPACK_SKIP_ROWS, 0);
        GlStateManager._pixelStore(GL11.GL_UNPACK_ALIGNMENT, format.components());
        var own = texture.getFormat();
        GL11.glTexSubImage2D(GL11.GL_TEXTURE_2D, mip, x, y, width, height, own.external, own.type, data);
        GlStateManager._pixelStore(GL11.GL_UNPACK_ROW_LENGTH, 0);
        GlStateManager._bindTexture(previous);
    }

    @Override
    public void copyTextureToTexture(GpuTexture from, GpuTexture to, int mip, int toX, int toY, int fromX, int fromY, int width, int height) {
        if (Gpu.caps().copyImage) {
            GL43.glCopyImageSubData(((GlTexture) from).id, GL11.GL_TEXTURE_2D, mip, fromX, fromY, 0, ((GlTexture) to).id, GL11.GL_TEXTURE_2D, mip, toX, toY, 0, width, height, 1);
            return;
        }
        int read = GL11.glGetInteger(GL30.GL_READ_FRAMEBUFFER_BINDING), draw = GL11.glGetInteger(GL30.GL_DRAW_FRAMEBUFFER_BINDING);
        boolean depth = from.getFormat().hasDepthAspect();
        // Creating either FBO binds both targets, including on the first copy after a resize.
        int source = depth ? Framebuffers.of(null, Gpu.view(from)) : Framebuffers.of(Gpu.view(from), null);
        int destination = depth ? Framebuffers.of(null, Gpu.view(to)) : Framebuffers.of(Gpu.view(to), null);
        GL30.glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER, source);
        GL30.glBindFramebuffer(GL30.GL_DRAW_FRAMEBUFFER, destination);
        GL30.glBlitFramebuffer(fromX, fromY, fromX + width, fromY + height, toX, toY, toX + width, toY + height,
                depth ? GL11.GL_DEPTH_BUFFER_BIT : GL11.GL_COLOR_BUFFER_BIT, GL11.GL_NEAREST);
        GL30.glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER, read);
        GL30.glBindFramebuffer(GL30.GL_DRAW_FRAMEBUFFER, draw);
    }

    @Override public GpuFence createFence() { return new GlFence(); }
}
