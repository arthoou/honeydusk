package honeydusk.budget;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import net.minecraft.client.Minecraft;

// the image the world is drawn on while it is drawn smaller
final class WorldImage {
    private WorldImage() {}

    static RenderTarget make(int width, int height) {
        var target = new TextureTarget(width, height, true, Minecraft.ON_OSX);
        target.setClearColor(0.0f, 0.0f, 0.0f, 0.0f);
        return target;
    }

    static void clear(RenderTarget target) { target.clear(Minecraft.ON_OSX); }
}
