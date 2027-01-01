package honeydusk.mixin.forge;

import java.util.Map;
import net.minecraft.client.color.block.BlockColor;
import net.minecraft.client.color.block.BlockColors;
import net.minecraft.core.Holder;
import net.minecraft.world.level.block.Block;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

// Forge keeps the tints of the blocks in a map, by the holder of the block
@Mixin(BlockColors.class)
public interface BlockColorsForgeMixin {
    @Accessor("blockColors") Map<Holder.Reference<Block>, BlockColor> honeydusk$byHolder();
}
