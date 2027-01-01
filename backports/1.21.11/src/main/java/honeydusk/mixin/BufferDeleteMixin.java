package honeydusk.mixin;

import com.mojang.blaze3d.opengl.GlStateManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import honeydusk.render.BufferTextures;

@Mixin(value = GlStateManager.class, remap = false)
abstract class BufferDeleteMixin {
    @Inject(require = 1, method = "_glDeleteBuffers", at = @At("HEAD"))
    private static void honeydusk$forget(int buffer, CallbackInfo info) {
        BufferTextures.forget();
    }
}
