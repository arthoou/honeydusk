package honeydusk.mixin;

import com.mojang.blaze3d.vertex.VertexBuffer;
import com.mojang.blaze3d.vertex.VertexFormat;
import honeydusk.compat.Immediate;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(VertexFormat.class)
abstract class StreamFormatMixin {
    @Inject(require = 1, method = "getImmediateDrawVertexBuffer", at = @At("RETURN"))
    private void honeydusk$immediate(CallbackInfoReturnable<VertexBuffer> buffer) { ((Immediate) buffer.getReturnValue()).honeydusk$immediate(); }
}
