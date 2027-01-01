package honeydusk.mixin.neoforge;

import net.minecraft.client.renderer.blockentity.BlockEntityRenderDispatcher;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import honeydusk.render.EntityPace;

@Mixin(BlockEntityRenderDispatcher.class)
// the forms of these methods that NeoForge has beside the game's own; Mixins applies this only on NeoForge
abstract class EntityPaceBlockNeoForgeMixin {
    @Shadow private net.minecraft.world.phys.Vec3 cameraPos;

    @Shadow
    public abstract <E extends BlockEntity, S extends BlockEntityRenderState> net.minecraft.client.renderer.blockentity.BlockEntityRenderer<E, S> getRenderer(E block);

    private static final String CULLED = "tryExtractRenderState(Lnet/minecraft/world/level/block/entity/BlockEntity;FLnet/minecraft/client/renderer/feature/ModelFeatureRenderer$CrumblingOverlay;"
            + "Lnet/minecraft/client/renderer/culling/Frustum;)Lnet/minecraft/client/renderer/blockentity/state/BlockEntityRenderState;";

    @Unique
    private boolean honeydusk$near(BlockEntity block) {
        var renderer = getRenderer(block);
        return renderer != null && renderer.shouldRender(block, cameraPos);
    }

    @Inject(require = 0, method = CULLED, at = @At("HEAD"), cancellable = true)
    private void honeydusk$keptInView(BlockEntity block, float partialTicks, ModelFeatureRenderer.CrumblingOverlay breaking, Frustum view,
                                      CallbackInfoReturnable<BlockEntityRenderState> info) {
        if (EntityPace.keeps(block, breaking, honeydusk$near(block))) info.setReturnValue(null);
    }
    @Inject(require = 0, method = CULLED, at = @At("RETURN"))
    private void honeydusk$posedInView(BlockEntity block, float partialTicks, ModelFeatureRenderer.CrumblingOverlay breaking, Frustum view,
                                       CallbackInfoReturnable<BlockEntityRenderState> info) {
        EntityPace.posed(block, info.getReturnValue(), breaking);
    }
}
