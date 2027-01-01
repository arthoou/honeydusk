package honeydusk.mixin.neoforge;

import honeydusk.compat.LayerEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.RenderType;
import net.neoforged.neoforge.client.ClientHooks;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

@Mixin(LevelRenderer.class)
abstract class LayerEventsNeoForgeMixin implements LayerEvents {
    @Shadow private int ticks;

    @Override
    public void honeydusk$afterLayer(RenderType type, Matrix4f modelView, Matrix4f projection) {
        var renderer = (LevelRenderer) (Object) this;
        // NeoForge fires the event with the layer still active, even if no sections were visible.
        type.setupRenderState();
        try {
            ClientHooks.dispatchRenderStage(type, renderer, modelView, projection, ticks,
                    Minecraft.getInstance().gameRenderer.getMainCamera(), renderer.getFrustum());
        } finally {
            type.clearRenderState();
        }
    }
}
