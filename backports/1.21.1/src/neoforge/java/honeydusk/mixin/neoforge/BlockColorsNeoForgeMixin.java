package honeydusk.mixin.neoforge;

import java.util.Map;
import net.minecraft.client.color.block.BlockColor;
import net.minecraft.client.color.block.BlockColors;
import net.minecraft.world.level.block.Block;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

// NeoForge keeps the tints of the blocks in a map, by block
@Mixin(BlockColors.class)
public interface BlockColorsNeoForgeMixin {
    @Accessor("blockColors") Map<Block, BlockColor> honeydusk$byBlock();
}
