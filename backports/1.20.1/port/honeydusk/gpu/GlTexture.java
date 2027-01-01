package honeydusk.gpu;

import com.mojang.blaze3d.platform.GlStateManager;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL12;
import org.lwjgl.opengl.GL13;
import org.lwjgl.opengl.GL30;

// a texture of honeydusk.gpu: one it made, or one of the game's (a render target, an atlas, the lightmap) only looked at
public final class GlTexture extends GpuTexture {
    final int id;
    private final boolean owned;
    private boolean closed;

    GlTexture(int usage, String label, TextureFormat format, int width, int height, int layers, int mips) {
        super(usage, label, format, width, height, layers, mips);
        owned = true;
        id = GL11.glGenTextures();
        int previous = GL11.glGetInteger(GL11.GL_TEXTURE_BINDING_2D);
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, id);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL12.GL_TEXTURE_MAX_LEVEL, mips - 1);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL12.GL_TEXTURE_BASE_LEVEL, 0);
        for (int mip = 0; mip < mips; mip++) {
            GL11.glTexImage2D(GL11.GL_TEXTURE_2D, mip, format.internal, getWidth(mip), getHeight(mip), 0, format.external, format.type, (java.nio.ByteBuffer) null);
        }
        if (format == TextureFormat.DEPTH32) GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL30.GL_TEXTURE_COMPARE_MODE, GL11.GL_NONE);
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, previous);
        Gpu.label(GL11.GL_TEXTURE, id, () -> label);
    }

    // a texture the game owns; Honeydusk never deletes it
    private GlTexture(int id, String label, TextureFormat format, int width, int height, int mips) {
        super(USAGE_TEXTURE_BINDING | USAGE_RENDER_ATTACHMENT | USAGE_COPY_SRC | USAGE_COPY_DST, label, format, width, height, 1, mips);
        this.id = id;
        owned = false;
    }

    public static GlTexture wrap(int id, String label, TextureFormat format, int width, int height) {
        return new GlTexture(id, label, format, width, height, 1);
    }

    public int id() { return id; }

    boolean owned() { return owned; }

    @Override public boolean isClosed() { return closed; }

    @Override
    public void close() {
        if (closed) return;
        closed = true;
        Gpu.forgetView(this);
        Framebuffers.forget(this);
        if (owned) GlStateManager._deleteTexture(id);
    }

    static void unit(int unit) { GL13.glActiveTexture(GL13.GL_TEXTURE0 + unit); }
}
