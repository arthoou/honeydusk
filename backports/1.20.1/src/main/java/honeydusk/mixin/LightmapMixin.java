package honeydusk.mixin;

import honeydusk.compat.Lightmap;
import honeydusk.visuals.Atmosphere;
import net.minecraft.client.renderer.LightTexture;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// the lightmap is drawn as 26.1 draws it, with the atmosphere over it (see honeydusk.compat.Lightmap)
@Mixin(LightTexture.class)
abstract class LightmapMixin {
    @Inject(method = "updateLightTexture", at = @At("HEAD"), cancellable = true)
    private void honeydusk$lightmap(float partialTick, CallbackInfo info) {
        // the atmosphere follows every frame, the lightmap is written only when the game asks for it
        Atmosphere.frame(partialTick);
        if (Lightmap.update((LightTexture) (Object) this, partialTick)) info.cancel();
    }
}
