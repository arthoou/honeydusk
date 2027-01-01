package honeydusk.mixin;

import com.mojang.blaze3d.vertex.BufferBuilder;
import honeydusk.render.TranslucentFaces;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

// 1.20.1 sorts the faces of a section again by restoring its old sort state into a builder and taking a new one out, and
// writes the sorted indices as the builder ends. The faces' directions go over to the new state, and the faces turned away
// are left out of the indices the builder ends with, as 1.21.1 does where it builds a sorted index buffer.
@Mixin(BufferBuilder.class)
abstract class SortCarryMixin {
    @Unique private BufferBuilder.SortState honeydusk$restored, honeydusk$made;

    @Inject(method = "begin", at = @At("HEAD"))
    private void honeydusk$begin(CallbackInfo info) { honeydusk$restored = honeydusk$made = null; }

    @Inject(method = "restoreSortState", at = @At("HEAD"))
    private void honeydusk$restored(BufferBuilder.SortState state, CallbackInfo info) { honeydusk$restored = state; }

    @Inject(method = "getSortState", at = @At("RETURN"))
    private void honeydusk$made(CallbackInfoReturnable<BufferBuilder.SortState> result) {
        var made = result.getReturnValue();
        if (honeydusk$restored instanceof TranslucentFaces.Sorted old && old.honeydusk$facings() != null) {
            ((TranslucentFaces.Sorted) made).honeydusk$facings(old.honeydusk$facings(), old.honeydusk$origin());
        }
        honeydusk$made = made;
    }

    @Inject(method = "end", at = @At("RETURN"))
    private void honeydusk$ended(CallbackInfoReturnable<BufferBuilder.RenderedBuffer> result) {
        var made = honeydusk$made;
        honeydusk$restored = honeydusk$made = null;
        if (made != null && result.getReturnValue() != null) TranslucentFaces.leaveOut(result.getReturnValue().indexBuffer(), made);
    }
}
