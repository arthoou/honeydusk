package honeydusk.mixin;

import com.mojang.blaze3d.opengl.GlStateManager;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(targets = "com.mojang.blaze3d.opengl.GlCommandEncoder")
abstract class FramebufferBindMixin {
    private static final boolean KEEP = !"false".equalsIgnoreCase(System.getProperty("honeydusk.keep-framebuffer"));


    @Redirect(require = 1, method = {"createRenderPass(Ljava/util/function/Supplier;Lcom/mojang/blaze3d/textures/GpuTextureView;Ljava/util/OptionalInt;Lcom/mojang/blaze3d/textures/GpuTextureView;Ljava/util/OptionalDouble;)Lcom/mojang/blaze3d/systems/RenderPass;", "finishRenderPass", "clearColorAndDepthTextures", "clearDepthTexture"},
            at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/opengl/GlStateManager;_glBindFramebuffer(II)V"))
    private void honeydusk$bind(int target, int framebuffer) {
        if (framebuffer != 0 || !KEEP) GlStateManager._glBindFramebuffer(target, framebuffer);
    }

    @Inject(require = 1, method = "presentTexture", at = @At("HEAD"))
    private void honeydusk$show(CallbackInfo info) {
        GlStateManager._glBindFramebuffer(36160, 0);
    }
}