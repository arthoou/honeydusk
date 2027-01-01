package honeydusk.mixin;

import honeydusk.photo.PhotoMode;
import net.minecraft.client.Camera;
import net.minecraft.client.renderer.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

// the field of view of a photo; 1.21.11 works it out in the game renderer, 26.1 in the camera
@Mixin(GameRenderer.class)
abstract class PhotoFovMixin {
    @Inject(method = "getFov", at = @At("RETURN"), cancellable = true)
    private void honeydusk$photoField(Camera camera, float partialTick, boolean useSetting, CallbackInfoReturnable<Float> field) {
        if (PhotoMode.on()) field.setReturnValue(PhotoMode.field(field.getReturnValue()));
    }
}
