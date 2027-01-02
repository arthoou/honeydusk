package honeydusk.mixin;

import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import honeydusk.compat.Unseen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(BufferUploader.class)
abstract class UnseenDrawMixin {
    @Inject(method = {"drawWithShader", "draw"}, at = @At("HEAD"), cancellable = true)
    private static void honeydusk$unseen(BufferBuilder.RenderedBuffer mesh, CallbackInfo info) {
        if (!Unseen.on()) return;
        mesh.release();
        info.cancel();
    }
}
