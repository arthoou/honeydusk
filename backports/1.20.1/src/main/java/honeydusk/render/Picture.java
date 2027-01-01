package honeydusk.render;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.platform.TextureUtil;
import honeydusk.gpu.GpuTextureView;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.AbstractTexture;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;

// a picture of the mod's own under a name the game finds it by
public final class Picture extends AbstractTexture {
    public final int width, height;

    private Picture(int width, int height, boolean smooth) {
        this.width = width;
        this.height = height;
        TextureUtil.prepareImage(getId(), width, height);
        setFilter(smooth, false);
    }

    @Override public void load(ResourceManager resources) {}

    // hands an image over to be drawn under the name
    public static void show(String label, ResourceLocation name, NativeImage image) {
        Minecraft.getInstance().getTextureManager().register(name, new DynamicTexture(image));
    }

    // takes a picture away from the game and off the graphics card
    public static void drop(ResourceLocation name) { Minecraft.getInstance().getTextureManager().release(name); }

    // an empty picture that is written to again and again
    public static Picture blank(String label, ResourceLocation name, int width, int height, boolean smooth) {
        var picture = new Picture(width, height, smooth);
        Minecraft.getInstance().getTextureManager().register(name, picture);
        return picture;
    }

    public void write(NativeImage image) {
        bind();
        image.upload(0, 0, 0, false);
    }

    public static GpuTextureView view(ResourceLocation name) { return honeydusk.gpu.Gpu.texture(Minecraft.getInstance().getTextureManager().getTexture(name).getId()); }
}
