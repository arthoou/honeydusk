package honeydusk.mixin;

import honeydusk.compat.CompiledSectionFacts;

import honeydusk.compat.ChunkSectionLayer;
import honeydusk.compat.Land;
import honeydusk.compat.SectionDraw;
import honeydusk.render.FaceCulling;
import honeydusk.render.SectionBounds;
import honeydusk.render.TerrainBatches;
import net.minecraft.client.renderer.chunk.ChunkRenderDispatcher;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

// While Honeydusk batches the land, a mesh lies in the shared buffers of Land and not in the section's buffers. 1.21.1 makes
// the mesh before it knows what was built, so what Honeydusk keeps of the build is put here when it is made (see CompileOrderMixin).
@Mixin(ChunkRenderDispatcher.CompiledChunk.class)
abstract class CompiledSectionMeshMixin implements FaceCulling.Access, SectionBounds.Access, Land.Mesh, CompiledSectionFacts {
    // the game makes its empty meshes while the class is set up, before anything of Honeydusk's in it is
    @Unique private final SectionDraw[] honeydusk$draws = new SectionDraw[SectionDraw.LAYERS];
    @Unique private boolean honeydusk$shared;
    @Unique private boolean honeydusk$dropped;
    @Unique private volatile boolean honeydusk$sorting;
    @Unique private FaceCulling.Groups honeydusk$groups;
    @Unique private long honeydusk$bounds = SectionBounds.WHOLE;
    @Unique private TerrainBatches.Plan honeydusk$plan;

    @Override
    public void honeydusk$built(net.minecraft.client.renderer.chunk.ChunkRenderDispatcher.RenderChunk.RebuildTask.CompileResults results) {
        honeydusk$shared = Land.shared();
        honeydusk$bounds = SectionBounds.of(results);
        honeydusk$groups = FaceCulling.group(results);
    }

    @Override public boolean honeydusk$sorting() { return honeydusk$sorting; }

    @Override public void honeydusk$sorting(boolean sorting) { honeydusk$sorting = sorting; }

    @Override public SectionDraw[] honeydusk$draws() { return honeydusk$draws; }

    @Override public boolean honeydusk$shared() { return honeydusk$shared; }

    @Override public void honeydusk$shared(boolean shared) { honeydusk$shared = shared; }

    @Override public boolean honeydusk$dropped() { return honeydusk$dropped; }

    @Override public void honeydusk$dropped(boolean dropped) { honeydusk$dropped = dropped; }

    @Override public FaceCulling.Groups honeydusk$groups() { return honeydusk$groups; }

    @Override public SectionDraw honeydusk$opaqueDraw(int layer) { return Land.translucent(ChunkSectionLayer.values()[layer]) ? null : honeydusk$draws[layer]; }

    @Override public TerrainBatches.Plan honeydusk$plan() { return honeydusk$plan; }

    @Override public void honeydusk$plan(TerrainBatches.Plan plan) { honeydusk$plan = plan; }

    @Override public long honeydusk$bounds() { return honeydusk$bounds; }
}
