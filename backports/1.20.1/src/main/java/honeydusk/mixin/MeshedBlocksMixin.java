package honeydusk.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import honeydusk.render.BuriedBlocks;
import honeydusk.visuals.Doors;
import net.minecraft.client.renderer.chunk.RenderChunkRegion;
import net.minecraft.client.renderer.chunk.ChunkRenderDispatcher;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

// A buried block, and a door drawn apart, are left out of the section's mesh. The block's shape is asked, not its drawing,
// so this holds whoever draws the block: the game, NeoForge, or Fabric's renderer.
@Mixin(targets = "net.minecraft.client.renderer.chunk.ChunkRenderDispatcher$RenderChunk$RebuildTask", priority = 900)
abstract class MeshedBlocksMixin {
    @WrapOperation(method = "compile", require = 1, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/block/state/BlockState;getRenderShape()Lnet/minecraft/world/level/block/RenderShape;"))
    private RenderShape honeydusk$inSight(BlockState state, Operation<RenderShape> shape, @Local RenderChunkRegion region,
                                          @Local(ordinal = 2) BlockPos pos) {
        var drawn = shape.call(state);
        if (drawn != RenderShape.MODEL) return drawn;
        boolean hidden = state.isSolidRender(net.minecraft.world.level.EmptyBlockGetter.INSTANCE, BlockPos.ZERO)
                ? region instanceof BuriedBlocks buried && buried.honeydusk$buried(pos) : Doors.hides(pos, state);
        return hidden ? RenderShape.INVISIBLE : drawn;
    }
}
