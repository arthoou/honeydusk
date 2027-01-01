package honeydusk.mixin;

import honeydusk.shader.VisualsShaders;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.server.packs.resources.ResourceProvider;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// Honeydusk's shaders and post effects, made as the game loads its own shaders (1.21.1 does it in GameRenderer). They go to
// honeydusk.gpu, which also lays Honeydusk's patches over the shaders it reads.
@Mixin(GameRenderer.class)
abstract class VisualsShadersMixin {
    @Inject(method = "reloadShaders", at = @At("HEAD"))
    private void honeydusk$shaders(ResourceProvider provider, CallbackInfo info) {
        VisualsShaders.reload();
    }
}
