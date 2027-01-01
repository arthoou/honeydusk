package honeydusk.mixin;

import net.minecraft.client.renderer.chunk.ChunkRenderDispatcher;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import net.minecraft.client.renderer.chunk.ChunkRenderDispatcher;
import honeydusk.render.TerrainBatches;
import honeydusk.visuals.SunShadows;
import honeydusk.render.SeenSections;
import honeydusk.render.SkySight;

@Mixin(ChunkRenderDispatcher.RenderChunk.class)
abstract class RenderSectionMarkMixin implements SeenSections.Mark {
    @Unique private int honeydusk$listing;

    @Override public int honeydusk$listing() { return honeydusk$listing; }

    @Override public void honeydusk$listing(int listing) { honeydusk$listing = listing; }

    // a build kept is told from honeydusk.mixin.SectionOrderMixin, where 1.20.1 writes it
    @Inject(require = 1, method = "reset", at = @At("RETURN"))
    private void honeydusk$meshDropped(CallbackInfo info) { TerrainBatches.meshChanged(); }
    // the writes to the shared buffers are told by honeydusk.compat.Land
}
