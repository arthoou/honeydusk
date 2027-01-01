package honeydusk.mixin;

import net.minecraft.client.renderer.chunk.SectionRenderDispatcher;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import net.minecraft.client.renderer.chunk.SectionRenderDispatcher;
import honeydusk.render.TerrainBatches;
import honeydusk.visuals.SunShadows;
import honeydusk.render.SeenSections;
import honeydusk.render.SkySight;

@Mixin(SectionRenderDispatcher.RenderSection.class)
abstract class RenderSectionMarkMixin implements SeenSections.Mark {
    @Unique private int honeydusk$listing;

    @Override public int honeydusk$listing() { return honeydusk$listing; }

    @Override public void honeydusk$listing(int listing) { honeydusk$listing = listing; }

    @Inject(require = 1, method = "setCompiled", at = @At("RETURN"))
    private void honeydusk$meshSet(SectionRenderDispatcher.CompiledSection mesh, CallbackInfo info) {
        TerrainBatches.meshChanged();
        SkySight.changed();
        SunShadows.meshChanged(((SectionRenderDispatcher.RenderSection) (Object) this).getOrigin());
    }

    @Inject(require = 1, method = "reset", at = @At("RETURN"))
    private void honeydusk$meshDropped(CallbackInfo info) { TerrainBatches.meshChanged(); }
    // the writes to the shared buffers are told by honeydusk.compat.Land
}
