package honeydusk.mixin;

import honeydusk.compat.Visible;
import honeydusk.render.SeenSections;
import honeydusk.render.TerrainBatches;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.culling.Frustum;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LevelRenderer.class)
abstract class VisibleListMixin {
    @Shadow @Final private ObjectArrayList<LevelRenderer.RenderChunkInfo> renderChunksInFrustum;

    // 1.20.1 empties the list in place wherever it is made again, as 1.21.1 does
    @Inject(require = 1, method = {"applyFrustum", "allChanged", "setLevel"}, at = @At(value = "INVOKE", target = "Lit/unimi/dsi/fastutil/objects/ObjectArrayList;clear()V"))
    private void honeydusk$listed(CallbackInfo info) {
        TerrainBatches.listChanged();
        Visible.clear();
    }

    // the sections in sight, as 1.21.1 lists them, and which of them hold what Honeydusk may leave out
    @Inject(require = 1, method = "applyFrustum", at = @At("TAIL"))
    private void honeydusk$taken(Frustum frustum, CallbackInfo info) {
        Visible.take(renderChunksInFrustum);
        SeenSections.listed(Visible.SECTIONS);
    }
}
