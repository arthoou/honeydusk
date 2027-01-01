package honeydusk.gpu;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL30;

// one framebuffer object for each pair of textures a pass draws into, made when first needed
final class Framebuffers {
    private record Key(int color, int colorMip, int depth) {}

    private static final Map<Key, Integer> MADE = new HashMap<>();

    private Framebuffers() {}

    static int of(GpuTextureView color, GpuTextureView depth) {
        var key = new Key(color == null ? 0 : ((GlTexture) color.texture()).id, color == null ? 0 : color.baseMipLevel(), depth == null ? 0 : ((GlTexture) depth.texture()).id);
        Integer known = MADE.get(key);
        if (known != null) return known;
        int id = GL30.glGenFramebuffers();
        GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, id);
        if (color != null) GL30.glFramebufferTexture2D(GL30.GL_FRAMEBUFFER, GL30.GL_COLOR_ATTACHMENT0, GL11.GL_TEXTURE_2D, key.color, key.colorMip);
        else {
            GL11.glDrawBuffer(GL11.GL_NONE);
            GL11.glReadBuffer(GL11.GL_NONE);
        }
        if (depth != null) GL30.glFramebufferTexture2D(GL30.GL_FRAMEBUFFER, GL30.GL_DEPTH_ATTACHMENT, GL11.GL_TEXTURE_2D, key.depth, 0);
        int status = GL30.glCheckFramebufferStatus(GL30.GL_FRAMEBUFFER);
        if (status != GL30.GL_FRAMEBUFFER_COMPLETE) throw new IllegalStateException("framebuffer for " + key + " is not complete: " + status);
        MADE.put(key, id);
        return id;
    }

    // a texture went away: so do the framebuffers that drew into it
    static void forget(GlTexture texture) {
        for (Iterator<Map.Entry<Key, Integer>> each = MADE.entrySet().iterator(); each.hasNext(); ) {
            var entry = each.next();
            if (entry.getKey().color == texture.id || entry.getKey().depth == texture.id) {
                GL30.glDeleteFramebuffers(entry.getValue());
                each.remove();
            }
        }
    }
}
