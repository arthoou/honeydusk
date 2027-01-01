package honeydusk.mixin;

import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import honeydusk.compat.Land;
import honeydusk.compat.SectionDraw;
import net.minecraft.client.renderer.chunk.ChunkSectionLayer;
import net.minecraft.client.renderer.chunk.CompiledSectionMesh;
import net.minecraft.client.renderer.chunk.SectionCompiler;
import net.minecraft.client.renderer.chunk.SectionMesh;
import net.minecraft.client.renderer.chunk.TranslucencyPointOfView;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import honeydusk.render.FaceCulling;
import honeydusk.render.SectionBounds;
import honeydusk.render.TerrainBatches;

// While Honeydusk batches the land, a mesh lies in the shared buffers of Land and not in buffers of its own.
@Mixin(CompiledSectionMesh.class)
abstract class CompiledSectionMeshMixin implements FaceCulling.Access, SectionBounds.Access, Land.Mesh {
    @Unique private static final ChunkSectionLayer[] honeydusk$LAYERS = ChunkSectionLayer.values();
    @Unique private final SectionDraw[] honeydusk$draws = new SectionDraw[honeydusk$LAYERS.length];
    @Unique private boolean honeydusk$shared;
    @Unique private FaceCulling.Groups honeydusk$groups;
    @Unique private long honeydusk$bounds = SectionBounds.WHOLE;
    @Unique private TerrainBatches.Plan honeydusk$plan;

    @Inject(method = "<init>", at = @At("RETURN"))
    private void honeydusk$group(TranslucencyPointOfView pointOfView, SectionCompiler.Results results, CallbackInfo info) {
        honeydusk$shared = Land.shared();
        honeydusk$bounds = SectionBounds.of(results);
        honeydusk$groups = FaceCulling.group(results);
    }

    @Inject(method = "uploadMeshLayer", at = @At("HEAD"), cancellable = true)
    private void honeydusk$upload(ChunkSectionLayer layer, MeshData data, long section, CallbackInfo info) {
        if (!honeydusk$shared) return;
        Land.upload((SectionMesh) this, layer, data);
        info.cancel();
    }

    @Inject(method = "uploadLayerIndexBuffer", at = @At("HEAD"), cancellable = true)
    private void honeydusk$indices(ChunkSectionLayer layer, ByteBufferBuilder.Result result, long section, CallbackInfo info) {
        if (!honeydusk$shared) return;
        Land.indices((SectionMesh) this, layer, result.byteBuffer());
        info.cancel();
    }

    @Inject(method = "hasRenderableLayers", at = @At("HEAD"), cancellable = true)
    private void honeydusk$any(CallbackInfoReturnable<Boolean> result) {
        if (!honeydusk$shared) return;
        for (var draw : honeydusk$draws) {
            if (draw != null) {
                result.setReturnValue(true);
                return;
            }
        }
        result.setReturnValue(false);
    }

    @Inject(method = "isEmpty", at = @At("HEAD"), cancellable = true)
    private void honeydusk$empty(ChunkSectionLayer layer, CallbackInfoReturnable<Boolean> result) {
        if (honeydusk$shared) result.setReturnValue(honeydusk$draws[layer.ordinal()] == null);
    }

    @Inject(method = "hasTranslucentGeometry", at = @At("HEAD"), cancellable = true)
    private void honeydusk$sheer(CallbackInfoReturnable<Boolean> result) {
        if (honeydusk$shared) result.setReturnValue(honeydusk$draws[ChunkSectionLayer.TRANSLUCENT.ordinal()] != null);
    }

    @Inject(method = "close", at = @At("HEAD"))
    private void honeydusk$close(CallbackInfo info) {
        if (honeydusk$shared) Land.drop((SectionMesh) this);
        java.util.Arrays.fill(honeydusk$draws, null);
    }

    @Override public SectionDraw[] honeydusk$draws() { return honeydusk$draws; }

    @Override public boolean honeydusk$shared() { return honeydusk$shared; }

    @Override public void honeydusk$shared(boolean shared) { honeydusk$shared = shared; }

    @Override public FaceCulling.Groups honeydusk$groups() { return honeydusk$groups; }

    @Override public SectionDraw honeydusk$opaqueDraw(int layer) { return Land.translucent(honeydusk$LAYERS[layer]) ? null : honeydusk$draws[layer]; }

    @Override public TerrainBatches.Plan honeydusk$plan() { return honeydusk$plan; }

    @Override public void honeydusk$plan(TerrainBatches.Plan plan) { honeydusk$plan = plan; }

    @Override public long honeydusk$bounds() { return honeydusk$bounds; }
}
