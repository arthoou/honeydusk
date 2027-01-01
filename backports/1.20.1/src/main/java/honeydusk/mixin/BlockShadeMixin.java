package honeydusk.mixin;

import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderDispatcher;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import honeydusk.visuals.BodyShadows;

// chests, beds and the like are darker in the shade, as the land about them is
@Mixin(BlockEntityRenderDispatcher.class)
abstract class BlockShadeMixin {
    @ModifyArg(method = "setupAndRender", index = 4, require = 0, at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/blockentity/BlockEntityRenderer;"
            + "render(Lnet/minecraft/world/level/block/entity/BlockEntity;FLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;II)V"))
    private static int honeydusk$shaded(int light, @Local(argsOnly = true) BlockEntity block) {
        return block.getLevel() == null ? light : BodyShadows.shaded(light, block.getBlockPos());
    }
}
