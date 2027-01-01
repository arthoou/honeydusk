package honeydusk.mixin;

import net.minecraft.client.renderer.chunk.SectionRenderDispatcher;
import net.minecraft.world.level.chunk.LevelChunkSection;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import honeydusk.render.SectionSight;

@Mixin(LevelChunkSection.class)
abstract class SectionBlocksMixin implements SectionSight.Blocks {
    @Unique private volatile SectionRenderDispatcher.CompiledSection honeydusk$sight;
    @Unique private int honeydusk$arrivals;

    @Override
    public SectionRenderDispatcher.CompiledSection honeydusk$sight() { return honeydusk$sight; }

    @Override
    public synchronized int honeydusk$arrived() {
        honeydusk$sight = null;
        return ++honeydusk$arrivals;
    }

    @Override
    public synchronized void honeydusk$foreseen(SectionRenderDispatcher.CompiledSection sight, int arrival) { if (arrival == honeydusk$arrivals) honeydusk$sight = sight; }
}
