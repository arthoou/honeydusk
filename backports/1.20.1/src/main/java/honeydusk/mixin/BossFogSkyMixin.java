package honeydusk.mixin;

import net.minecraft.client.renderer.LevelRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import honeydusk.visuals.EndSky;

@Mixin(LevelRenderer.class)
abstract class BossFogSkyMixin {
    // 1.20.1 hands the sky whether the fog is thick, and draws no sky in it; in the fog of a boss the End's sky still shows
    @ModifyArg(method = "renderLevel", index = 4, at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/LevelRenderer;"
            + "renderSky(Lcom/mojang/blaze3d/vertex/PoseStack;Lorg/joml/Matrix4f;FLnet/minecraft/client/Camera;ZLjava/lang/Runnable;)V"))
    private boolean honeydusk$thick(boolean thick) { return thick && !EndSky.behindFog(thick); }
}
