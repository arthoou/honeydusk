package honeydusk.mixin;

import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.chunk.SectionRenderDispatcher;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import honeydusk.budget.Timing;
import honeydusk.visuals.SunShadows;

@Mixin(LevelRenderer.class)
abstract class SunMapMixin {
    @Shadow private SectionRenderDispatcher sectionRenderDispatcher;
    @Shadow @Final private ObjectArrayList<SectionRenderDispatcher.RenderSection> visibleSections;

    // 26.1 draws the map at the start of renderLevel, once the frame was gathered; 1.21.11 gathers it inside renderLevel,
    // and the sky's part last, so the map follows that
    @Inject(method = "renderLevel", at = @At(value = "INVOKE", shift = At.Shift.AFTER, target = "Lnet/minecraft/client/renderer/SkyRenderer;extractRenderState("
            + "Lnet/minecraft/client/multiplayer/ClientLevel;FLnet/minecraft/client/Camera;Lnet/minecraft/client/renderer/state/SkyRenderState;)V"))
    private void honeydusk$sunMap(CallbackInfo info) {
        Timing.mark(Timing.CAST);
        SunShadows.update((LevelRenderer) (Object) this, sectionRenderDispatcher);
        Timing.mark(Timing.CASTED);
    }

    @Redirect(method = "compileSections", at = @At(value = "FIELD", opcode = 180,
            target = "Lnet/minecraft/client/renderer/LevelRenderer;visibleSections:Lit/unimi/dsi/fastutil/objects/ObjectArrayList;"))
    private ObjectArrayList<SectionRenderDispatcher.RenderSection> honeydusk$unseen(LevelRenderer renderer) { return SunShadows.withUnseen(visibleSections); }
}
