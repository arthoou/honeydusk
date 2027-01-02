package honeydusk.mixin;

import com.mojang.blaze3d.vertex.VertexConsumer;
import honeydusk.compat.Unseen;
import honeydusk.visuals.BodyShadows;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(MultiBufferSource.BufferSource.class)
abstract class UnseenBufferMixin {
    @Inject(method = "getBuffer", at = @At("HEAD"), cancellable = true)
    private void honeydusk$unseen(RenderType type, CallbackInfoReturnable<VertexConsumer> info) {
        if (Unseen.on()) info.setReturnValue(BodyShadows.NOTHING);
    }
}
