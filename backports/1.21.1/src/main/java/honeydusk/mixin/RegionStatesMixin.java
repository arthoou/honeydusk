package honeydusk.mixin;

import net.minecraft.client.renderer.chunk.RenderChunkRegion;
import org.spongepowered.asm.mixin.injection.Coerce;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;
import honeydusk.render.BuriedBlocks;

// the blocks of the section being built and a rim of two around it, each looked up once
@Mixin(RenderChunkRegion.class)
abstract class RegionStatesMixin implements BuriedBlocks {
    @Unique private static final int honeydusk$RIM = 2, honeydusk$WIDE = 16 + 2 * honeydusk$RIM;
    // 1.21.1 keeps whole chunks in a region: the section being built is told to it, see SectionCompilerMixin
    @Unique private int minSectionX, minSectionY, minSectionZ;
    @Unique private boolean honeydusk$placed;
    @Unique private static final Direction[] honeydusk$SIDES = Direction.values();
    @Unique private BlockState[] honeydusk$states;
    @Unique private final BlockPos.MutableBlockPos honeydusk$beside = new BlockPos.MutableBlockPos();

    @Shadow public abstract BlockState getBlockState(BlockPos pos);

    @Unique
    private int honeydusk$slot(BlockPos pos) {
        if (!honeydusk$placed) return -1;
        int x = pos.getX() - (minSectionX + 1 << 4) + honeydusk$RIM, y = pos.getY() - (minSectionY + 1 << 4) + honeydusk$RIM;
        int z = pos.getZ() - (minSectionZ + 1 << 4) + honeydusk$RIM;
        if (x < 0 || y < 0 || z < 0 || x >= honeydusk$WIDE || y >= honeydusk$WIDE || z >= honeydusk$WIDE) return -1;
        return (y * honeydusk$WIDE + z) * honeydusk$WIDE + x;
    }

    @Override
    public void honeydusk$building(net.minecraft.core.SectionPos section) {
        minSectionX = section.x() - 1;
        minSectionY = section.y() - 1;
        minSectionZ = section.z() - 1;
        honeydusk$states = null;
        honeydusk$placed = true;
    }

    @Redirect(require = 1, method = {"getBlockState", "getFluidState"}, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/chunk/RenderChunk;getBlockState(Lnet/minecraft/core/BlockPos;)Lnet/minecraft/world/level/block/state/BlockState;"))
    private BlockState honeydusk$once(@Coerce Object section, BlockPos pos) {
        int slot = honeydusk$slot(pos);
        if (slot < 0) return ((SectionCopyAccess) section).honeydusk$state(pos);
        var states = honeydusk$states;
        if (states == null) states = honeydusk$states = new BlockState[honeydusk$WIDE * honeydusk$WIDE * honeydusk$WIDE];
        var state = states[slot];
        if (state == null) state = states[slot] = ((SectionCopyAccess) section).honeydusk$state(pos);
        return state;
    }

    @Override
    public boolean honeydusk$buried(BlockPos pos) {
        for (var side : honeydusk$SIDES) if (!getBlockState(honeydusk$beside.setWithOffset(pos, side)).isSolidRender(net.minecraft.world.level.EmptyBlockGetter.INSTANCE, net.minecraft.core.BlockPos.ZERO)) return false;
        return true;
    }
}
