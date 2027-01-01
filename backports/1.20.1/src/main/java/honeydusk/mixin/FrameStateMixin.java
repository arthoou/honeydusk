package honeydusk.mixin;

import honeydusk.compat.GameRenderState;
import net.minecraft.client.Camera;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.LightTexture;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// the frame's camera, sky and matrices, kept as later versions keep them (honeydusk.compat.GameRenderState)
@Mixin(LevelRenderer.class)
abstract class FrameStateMixin {
    @Inject(method = "renderLevel", at = @At("HEAD"))
    private void honeydusk$frame(com.mojang.blaze3d.vertex.PoseStack pose, float partialTick, long nanos, boolean outline, Camera camera, GameRenderer renderer,
                                 LightTexture light, Matrix4f projection, CallbackInfo info) {
        honeydusk.visuals.SunShadows.beginFrame();
        GameRenderState.frame(camera, new Matrix4f(pose.last().pose()), projection, partialTick);
    }
}
