package honeydusk.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import honeydusk.visuals.FlowingCape;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.layers.CapeLayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

// the cape flows: the game's layer turns it as a whole, Honeydusk's strips hang from there (honeydusk.visuals.FlowingCape)
@Mixin(CapeLayer.class)
abstract class FlowingCapeMixin {
    @Redirect(method = "render(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;ILnet/minecraft/client/player/AbstractClientPlayer;FFFFFF)V",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/model/PlayerModel;renderCloak(Lcom/mojang/blaze3d/vertex/PoseStack;Lcom/mojang/blaze3d/vertex/VertexConsumer;II)V"))
    private void honeydusk$flow(PlayerModel<?> model, PoseStack pose, VertexConsumer buffer, int light, int overlay, PoseStack samePose, MultiBufferSource buffers,
                                int sameLight, AbstractClientPlayer player, float limbSwing, float limbAmount, float partialTick, float age, float yaw, float pitch) {
        if (FlowingCape.on()) FlowingCape.draw(pose, buffer, light, overlay, player, partialTick);
        else model.renderCloak(pose, buffer, light, overlay);
    }
}
