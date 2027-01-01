package honeydusk.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import honeydusk.render.BuriedBlocks;
import honeydusk.visuals.Doors;
import java.util.List;
import net.minecraft.client.renderer.block.BlockRenderDispatcher;
import net.minecraft.client.renderer.block.model.BlockModelPart;
import net.minecraft.client.renderer.chunk.SectionCompiler;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;



// a solid block with solid ones all around is left out of the land, and so is a door that is swinging, which is drawn on its own until it comes to rest
// Fabric API needs this call for itself, so it goes first. NeoForge has a second method of the name, the star takes both
@Mixin(value = SectionCompiler.class, priority = 900)
abstract class MeshedBlocksMixin {
    @Redirect(method = "compile*", require = 0, at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/block/BlockRenderDispatcher;renderBatched("
            + "Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/BlockAndTintGetter;"
            + "Lcom/mojang/blaze3d/vertex/PoseStack;Lcom/mojang/blaze3d/vertex/VertexConsumer;ZLjava/util/List;)V"))
    private void honeydusk$inSight(BlockRenderDispatcher renderer, BlockState state, BlockPos pos, BlockAndTintGetter level, PoseStack stack,
                                   VertexConsumer consumer, boolean cull, List<BlockModelPart> parts) {
        if (state.isSolidRender() ? level instanceof BuriedBlocks region && region.honeydusk$buried(pos) : Doors.hides(pos, state)) return;
        renderer.renderBatched(state, pos, level, stack, consumer, cull, parts);
    }
}
