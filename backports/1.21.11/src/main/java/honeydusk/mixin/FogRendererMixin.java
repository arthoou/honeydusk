package honeydusk.mixin;

import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.fog.FogData;
import net.minecraft.client.renderer.fog.FogRenderer;
import org.joml.Vector4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.Redirect;
import honeydusk.compat.GameRenderState;
import honeydusk.render.FogReach;
import honeydusk.visuals.Atmosphere;
import honeydusk.visuals.WaterAir;

// In 1.21.11 the fog is worked out and written in one go, so it is read and moved just before it is written.
@Mixin(FogRenderer.class)
abstract class FogRendererMixin {
    @ModifyVariable(method = "setupFog", ordinal = 0, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/fog/FogRenderer;updateBuffer(Ljava/nio/ByteBuffer;ILorg/joml/Vector4f;FFFFFF)V"))
    private Vector4f honeydusk$color(Vector4f color) {
        honeydusk$colorNow = color;
        return color;
    }

    @ModifyVariable(method = "setupFog", ordinal = 0, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/fog/FogRenderer;updateBuffer(Ljava/nio/ByteBuffer;ILorg/joml/Vector4f;FFFFFF)V"))
    private FogData honeydusk$reach(FogData made) {
        if (made != null && !honeydusk.visuals.DistantHorizonsFog.installed()) made.renderDistanceStart = Atmosphere.edgeStart(made.renderDistanceStart, made.renderDistanceEnd);
        GameRenderState.fog(made, honeydusk$colorNow == null ? new Vector4f() : honeydusk$colorNow);
        FogReach.update(made);
        return made;
    }

    @org.spongepowered.asm.mixin.Unique private static Vector4f honeydusk$colorNow;

    @Redirect(require = 0, method = "computeFogColor", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/player/LocalPlayer;getWaterVision()F"))
    private float honeydusk$sight(LocalPlayer player) {
        return WaterAir.sight(player.getWaterVision());
    }
}
