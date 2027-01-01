package honeydusk.render;

import net.minecraft.core.BlockPos;

public interface BuriedBlocks {
    // whether the block stands between six solid ones, so that no side of it can be seen
    boolean honeydusk$buried(BlockPos pos);

    // the section a region of 1.21.1 is being read for, so the blocks about it are kept as they are read
    void honeydusk$building(net.minecraft.core.SectionPos section);
}
