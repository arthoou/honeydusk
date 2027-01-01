package honeydusk.mixin;

import honeydusk.visuals.BiomeTints;
import net.minecraft.client.renderer.block.LiquidBlockRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockAndTintGetter;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

// lava takes the colour of the land around it; in 1.21.11 its plain white is a constant of tesselate
@Mixin(LiquidBlockRenderer.class)
abstract class FluidRendererMixin {
    @ModifyConstant(method = "tesselate", constant = @Constant(intValue = 16777215), require = 1)
    private int honeydusk$lavaCast(int color, BlockAndTintGetter level, BlockPos pos, com.mojang.blaze3d.vertex.VertexConsumer consumer,
                                  net.minecraft.world.level.block.state.BlockState state, net.minecraft.world.level.material.FluidState fluid) {
        return BiomeTints.lavaAt(pos);
    }
}
