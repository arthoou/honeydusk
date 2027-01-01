package honeydusk.mixin.forge;

import com.mojang.blaze3d.vertex.VertexConsumer;
import honeydusk.visuals.BiomeTints;
import net.minecraft.client.renderer.block.LiquidBlockRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

// Forge asks the type of a fluid for its colour, so lava takes the colour of the land around it right after that
@Mixin(LiquidBlockRenderer.class)
abstract class FluidRendererForgeMixin {
    @ModifyVariable(method = "tesselate", require = 1, index = 8, at = @At(value = "INVOKE_ASSIGN",
            target = "Lnet/minecraftforge/client/extensions/common/IClientFluidTypeExtensions;getTintColor("
                    + "Lnet/minecraft/world/level/material/FluidState;Lnet/minecraft/world/level/BlockAndTintGetter;"
                    + "Lnet/minecraft/core/BlockPos;)I"))
    private int honeydusk$lavaCast(int color, BlockAndTintGetter level, BlockPos pos, VertexConsumer consumer,
                                  BlockState state, FluidState fluid) {
        return fluid.is(FluidTags.LAVA) ? BiomeTints.lavaAt(pos) : color;
    }
}
