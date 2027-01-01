package honeydusk.compat;

import honeydusk.mixin.BlockColorsAccess;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.block.state.BlockState;

// whether the game tints a block, and with what colour where it stands; 26.1 asks a tint source of the block for both
public final class Tints {
    private Tints() {}

    // a loader that keeps the tints otherwise sets how they are looked up
    public static java.util.function.Predicate<BlockState> lookup;

    public static boolean has(BlockState state) {
        var colors = Minecraft.getInstance().getBlockColors();
        if (lookup != null) return lookup.test(state);
        return ((BlockColorsAccess) colors).honeydusk$colors().byId(BuiltInRegistries.BLOCK.getId(state.getBlock())) != null;
    }

    public static int color(BlockState state, BlockAndTintGetter level, BlockPos pos) {
        return Minecraft.getInstance().getBlockColors().getColor(state, level, pos, 0);
    }
}
