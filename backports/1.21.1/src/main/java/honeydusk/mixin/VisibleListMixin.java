package honeydusk.mixin;

import net.minecraft.client.renderer.LevelRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import honeydusk.render.TerrainBatches;

@Mixin(LevelRenderer.class)
abstract class VisibleListMixin {
    // 1.21.1 empties the list in place wherever it is made again
    @Inject(require = 1, method = {"applyFrustum", "allChanged", "setLevel"}, at = @At(value = "INVOKE", target = "Lit/unimi/dsi/fastutil/objects/ObjectArrayList;clear()V"))
    private void honeydusk$listed(CallbackInfo info) { TerrainBatches.listChanged(); }
}