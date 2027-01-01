package honeydusk.mixin;

import com.mojang.blaze3d.platform.GlStateManager;
import honeydusk.gpu.Gpu;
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

    @Inject(method = "_deleteTexture(I)V", at = @At("HEAD"))
    private static void honeydusk$forgetTexture(int id, CallbackInfo info) {
        Gpu.releaseWrappedTexture(id);
    }

    @Inject(method = "_deleteTextures([I)V", at = @At("HEAD"))
    private static void honeydusk$forgetTextures(int[] ids, CallbackInfo info) {
        for (int id : ids) Gpu.releaseWrappedTexture(id);
    }
}
