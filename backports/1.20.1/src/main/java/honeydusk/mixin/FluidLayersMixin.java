package honeydusk.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import honeydusk.compat.FluidOutput;
import java.util.Set;
import net.minecraft.client.renderer.ChunkBufferBuilderPack;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.BlockRenderDispatcher;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

// keeps the builders of the section being compiled where a fluid can reach any layer of them. 1.20.1 begins a layer inline in
// RebuildTask.compile, so the same is done here for a layer a fluid asks for.
@Mixin(targets = "net.minecraft.client.renderer.chunk.ChunkRenderDispatcher$RenderChunk$RebuildTask")
abstract class FluidLayersMixin {
    @WrapOperation(require = 1, method = "compile", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/block/BlockRenderDispatcher;"
            + "renderLiquid(Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/BlockAndTintGetter;Lcom/mojang/blaze3d/vertex/VertexConsumer;"
            + "Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/world/level/material/FluidState;)V"))
    private void honeydusk$builders(BlockRenderDispatcher blocks, BlockPos pos, BlockAndTintGetter level, VertexConsumer output, BlockState block,
                                    FluidState fluid, Operation<Void> draw, @Local(argsOnly = true) ChunkBufferBuilderPack pack,
                                    @Local Set<RenderType> begun) {
        if (FluidOutput.KEPT.get() != begun) {
            FluidOutput.KEPT.set(begun);
            FluidOutput.CURRENT.set(asked -> {
                BufferBuilder builder = pack.builder(asked.renderType());
                if (begun.add(asked.renderType())) builder.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.BLOCK);
                return builder;
            });
        }
        draw.call(blocks, pos, level, output, block, fluid);
    }

    @org.spongepowered.asm.mixin.injection.Inject(method = "compile", at = @At("RETURN"))
    private void honeydusk$done(org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable<?> result) {
        FluidOutput.CURRENT.remove();
        FluidOutput.KEPT.remove();
    }
}
