package honeydusk.compat;

import net.minecraft.client.renderer.RenderType;
import org.joml.Matrix4f;

// Loaders can notify other mods when Honeydusk draws a layer in place of the game.
public interface LayerEvents {
    void honeydusk$afterLayer(RenderType type, Matrix4f modelView, Matrix4f projection);
}
