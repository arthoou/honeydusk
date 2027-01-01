package honeydusk.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import honeydusk.visuals.Lids;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.blockentity.ChestRenderer;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.EnderChestBlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(ChestRenderer.class)
abstract class ChestLidMixin {
    // the chest stands turned to its facing and set back on its corner; its lid and its height follow the swing from here
    @WrapOperation(require = 0, method = "render(Lnet/minecraft/world/level/block/entity/BlockEntity;FLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;II)V",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/blockentity/ChestRenderer;"
                    + "render(Lcom/mojang/blaze3d/vertex/PoseStack;Lcom/mojang/blaze3d/vertex/VertexConsumer;Lnet/minecraft/client/model/geom/ModelPart;"
                    + "Lnet/minecraft/client/model/geom/ModelPart;Lnet/minecraft/client/model/geom/ModelPart;FII)V"))
    private void honeydusk$lid(ChestRenderer<?> renderer, PoseStack pose, VertexConsumer consumer, ModelPart lid, ModelPart lock, ModelPart bottom,
                               float eased, int light, int overlay, Operation<Void> draw, @Local(argsOnly = true) BlockEntity chest) {
        var state = chest.getBlockState();
        if (!Lids.on() || chest.getLevel() == null || !state.hasProperty(ChestBlock.FACING)) {
            draw.call(renderer, pose, consumer, lid, lock, bottom, eased, light, overlay);
            return;
        }
        // the game hands on the opening already eased, 1 - (1 - open)³
        float open = 1.0f - (float) Math.cbrt(1.0f - eased);
        Lids.swing(chest.getBlockPos(), open, state.getValue(ChestBlock.FACING), chest instanceof EnderChestBlockEntity);
        float tall = Lids.stood();
        if (tall != 1.0f) {
            // taller is thinner and flatter is wider, about the middle of the chest's foot
            float wide = 1.0f / (float) Math.sqrt(tall);
            pose.translate(0.5f, 0.0f, 0.5f);
            pose.scale(wide, tall, wide);
            pose.translate(-0.5f, 0.0f, -0.5f);
        }
        draw.call(renderer, pose, consumer, lid, lock, bottom, Lids.swung(), light, overlay);
    }
}
