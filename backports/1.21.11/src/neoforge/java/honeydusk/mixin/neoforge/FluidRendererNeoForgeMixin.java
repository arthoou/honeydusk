package honeydusk.mixin.neoforge;

import honeydusk.visuals.BiomeTints;
import net.minecraft.client.renderer.block.LiquidBlockRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import com.mojang.blaze3d.vertex.VertexConsumer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

// NeoForge asks the type of a fluid for its colour, so lava takes the colour of the land around it right after that
@Mixin(LiquidBlockRenderer.class)
abstract class FluidRendererNeoForgeMixin {
    @ModifyVariable(method = "tesselate", require = 1, remap = false, index = 9, at = @At(value = "INVOKE_ASSIGN", remap = false,
            target = "Lnet/neoforged/neoforge/client/extensions/common/IClientFluidTypeExtensions;getTintColor(Lnet/minecraft/world/level/material/FluidState;"
            + "Lnet/minecraft/world/level/BlockAndTintGetter;Lnet/minecraft/core/BlockPos;)I"))
    private int honeydusk$lavaCast(int color, BlockAndTintGetter level, BlockPos pos, VertexConsumer consumer, BlockState state, FluidState fluid) {
        return fluid.is(FluidTags.LAVA) ? BiomeTints.lavaAt(pos) : color;
    }
}
