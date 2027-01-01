package honeydusk.mixin.neoforge;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import honeydusk.render.BuriedBlocks;
import honeydusk.visuals.Doors;
import java.util.List;
import java.util.function.Function;
import net.minecraft.client.renderer.block.BlockRenderDispatcher;
import net.minecraft.client.renderer.block.model.BlockModelPart;
import net.minecraft.client.renderer.chunk.ChunkSectionLayer;
import net.minecraft.client.renderer.chunk.SectionCompiler;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

// the form of MeshedBlocksMixin for NeoForge, whose blocks find a buffer for each layer of their parts
@Mixin(value = SectionCompiler.class, priority = 900)
abstract class MeshedBlocksNeoForgeMixin {
    @Redirect(method = "compile*", require = 0, at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/block/BlockRenderDispatcher;renderBatched("
            + "Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/BlockAndTintGetter;"
            + "Lcom/mojang/blaze3d/vertex/PoseStack;Ljava/util/function/Function;ZLjava/util/List;)V"))
    private void honeydusk$inSight(BlockRenderDispatcher renderer, BlockState state, BlockPos pos, BlockAndTintGetter level, PoseStack stack,
                                   Function<ChunkSectionLayer, VertexConsumer> buffers, boolean cull, List<BlockModelPart> parts) {
        if (state.isSolidRender() ? level instanceof BuriedBlocks region && region.honeydusk$buried(pos) : Doors.hides(pos, state)) return;
        renderer.renderBatched(state, pos, level, stack, buffers, cull, parts);
    }
}
