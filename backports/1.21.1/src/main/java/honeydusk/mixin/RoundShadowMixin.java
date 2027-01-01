package honeydusk.mixin;

import honeydusk.visuals.BodyShadows;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Mixin(EntityRenderDispatcher.class)
abstract class RoundShadowMixin {
    @Shadow public abstract double distanceToSqr(double x, double y, double z);

    @ModifyArg(require = 0, method = "render", index = 3, at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/entity/EntityRenderDispatcher;"
            + "renderShadow(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;Lnet/minecraft/world/entity/Entity;FFLnet/minecraft/world/level/LevelReader;F)V"))
    private float honeydusk$rounded(float strength, @com.llamalad7.mixinextras.sugar.Local(argsOnly = true) Entity entity) {
        return BodyShadows.rounded(strength, distanceToSqr(entity.getX(), entity.getY(), entity.getZ()));
    }
}
