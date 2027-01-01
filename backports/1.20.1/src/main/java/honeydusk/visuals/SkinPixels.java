package honeydusk.visuals;

import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.ResourceLocation;

// the pixels of players' skins, which the game keeps beside the texture
public final class SkinPixels {
    private static final int SIDE = 64;

    private SkinPixels() {}

    // null while the skin is not here, empty when it is not a skin's size
    static int[] of(ResourceLocation skin) {
        var texture = Minecraft.getInstance().getTextureManager().getTexture(skin, null);
        if (texture == null) return null;
        if (texture instanceof DynamicTexture loaded) return loaded.getPixels() != null ? read(loaded.getPixels()) : null;
        // a downloaded skin of 1.21.1 keeps no pixels once sent to the card, so they are read back from it, once: the callers keep them
        if (!com.mojang.blaze3d.systems.RenderSystem.isOnRenderThread()) return null;
        int id = texture.getId();
        com.mojang.blaze3d.platform.GlStateManager._bindTexture(id);
        int wide = org.lwjgl.opengl.GL11.glGetTexLevelParameteri(org.lwjgl.opengl.GL11.GL_TEXTURE_2D, 0, org.lwjgl.opengl.GL11.GL_TEXTURE_WIDTH);
        int tall = org.lwjgl.opengl.GL11.glGetTexLevelParameteri(org.lwjgl.opengl.GL11.GL_TEXTURE_2D, 0, org.lwjgl.opengl.GL11.GL_TEXTURE_HEIGHT);
        if (wide == 0 || tall == 0) return null;
        if (wide != SIDE || tall != SIDE) return new int[0];
        try (var image = new NativeImage(wide, tall, false)) {
            image.downloadTexture(0, false);
            return read(image);
        }
    }

    static int[] read(NativeImage image) {
        if (image.getWidth() != SIDE || image.getHeight() != SIDE) return new int[0];
        int[] pixels = new int[SIDE * SIDE];
        for (int y = 0; y < SIDE; y++) for (int x = 0; x < SIDE; x++) pixels[x + y * SIDE] = honeydusk.compat.Pixels.get(image, x, y);
        return pixels;
    }
}
