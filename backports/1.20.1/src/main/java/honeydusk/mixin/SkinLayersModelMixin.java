package honeydusk.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import honeydusk.visuals.SkinLayers;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

// a player's outer layer stands off the body in blocks of its own pixels: drawn after the body, in its pose, with the flat
// layer it stands in for left out
@Mixin(LivingEntityRenderer.class)
abstract class SkinLayersModelMixin {
    @Redirect(method = "render(Lnet/minecraft/world/entity/LivingEntity;FFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/model/EntityModel;renderToBuffer(Lcom/mojang/blaze3d/vertex/PoseStack;Lcom/mojang/blaze3d/vertex/VertexConsumer;IIFFFF)V"))
    @SuppressWarnings({"rawtypes", "unchecked"})
    private void honeydusk$outerLayer(EntityModel model, PoseStack pose, VertexConsumer buffer, int light, int overlay, float red, float green, float blue, float alpha, LivingEntity entity, float yaw,
                                      float partialTick, PoseStack samePose, MultiBufferSource buffers, int sameLight) {
        var figure = model instanceof PlayerModel<?> player && entity instanceof AbstractClientPlayer avatar ? SkinLayers.figure(avatar) : null;
        if (figure == null) {
            model.renderToBuffer(pose, buffer, light, overlay, red, green, blue, alpha);
            return;
        }
        var player = (PlayerModel<?>) model;
        // the figure wears what the player chose to show, the flat layers give way to it
        figure.hat.visible = player.hat.visible;
        figure.jacket.visible = player.jacket.visible;
        figure.leftSleeve.visible = player.leftSleeve.visible;
        figure.rightSleeve.visible = player.rightSleeve.visible;
        figure.leftPants.visible = player.leftPants.visible;
        figure.rightPants.visible = player.rightPants.visible;
        player.hat.visible = player.jacket.visible = player.leftSleeve.visible = player.rightSleeve.visible = player.leftPants.visible = player.rightPants.visible = false;
        model.renderToBuffer(pose, buffer, light, overlay, red, green, blue, alpha);
        ((PlayerModel) player).copyPropertiesTo(figure);
        figure.hat.copyFrom(player.hat);
        figure.jacket.copyFrom(player.jacket);
        figure.leftSleeve.copyFrom(player.leftSleeve);
        figure.rightSleeve.copyFrom(player.rightSleeve);
        figure.leftPants.copyFrom(player.leftPants);
        figure.rightPants.copyFrom(player.rightPants);
        figure.renderToBuffer(pose, buffer, light, overlay, red, green, blue, alpha);
        // the game's own model is left as it found it for whoever draws it next
        player.hat.visible = figure.hat.visible;
        player.jacket.visible = figure.jacket.visible;
        player.leftSleeve.visible = figure.leftSleeve.visible;
        player.rightSleeve.visible = figure.rightSleeve.visible;
        player.leftPants.visible = figure.leftPants.visible;
        player.rightPants.visible = figure.rightPants.visible;
    }
}
