package honeydusk.mixin;

import honeydusk.photo.PhotoFigure;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(HumanoidModel.class)
abstract class PhotoPoseMixin {
    @Inject(method = "setupAnim(Lnet/minecraft/world/entity/LivingEntity;FFFFF)V", at = @At("TAIL"))
    private void honeydusk$photoPose(LivingEntity entity, float limbSwing, float limbAmount, float age, float headYaw, float headPitch, CallbackInfo info) {
        PhotoFigure.pose((HumanoidModel<?>) (Object) this, entity.getId());
    }
}
