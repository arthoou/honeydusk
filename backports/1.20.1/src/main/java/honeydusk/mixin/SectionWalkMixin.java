package honeydusk.mixin;

import honeydusk.compat.ReachedSet;
import honeydusk.render.SkySight;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import java.util.concurrent.atomic.AtomicReference;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.chunk.ChunkRenderDispatcher.RenderChunk;
import net.minecraft.client.renderer.culling.Frustum;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// 1.20.1 walks from the camera inside LevelRenderer, where 1.21.1 has SectionOcclusionGraph
@Mixin(LevelRenderer.class)
abstract class SectionWalkMixin implements SkySight.Walk {
    @Shadow @Final private AtomicReference<LevelRenderer.RenderChunkStorage> renderChunkStorage;
    @Shadow private int lastViewDistance;

    @Override
    public ObjectArrayList<RenderChunk> honeydusk$reached() {
        var storage = renderChunkStorage.get();
        return storage != null && storage.renderChunks instanceof ReachedSet set ? set.reached : null;
    }

    @Inject(require = 1, method = "applyFrustum", at = @At("HEAD"))
    private void honeydusk$listed(Frustum frustum, CallbackInfo info) { SkySight.listed(this, frustum, lastViewDistance); }
}
