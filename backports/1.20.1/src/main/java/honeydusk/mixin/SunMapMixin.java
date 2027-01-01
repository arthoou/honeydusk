package honeydusk.mixin;

import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.chunk.ChunkRenderDispatcher;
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
    @org.spongepowered.asm.mixin.Unique private static final it.unimi.dsi.fastutil.objects.ObjectArrayList<net.minecraft.client.renderer.LevelRenderer.RenderChunkInfo> honeydusk$COMPILED = new it.unimi.dsi.fastutil.objects.ObjectArrayList<>();

    @Shadow private ChunkRenderDispatcher chunkRenderDispatcher;

    // 26.1 draws the map at the start of renderLevel, once the frame was gathered; 1.21.1 knows the sections in sight once they
    // are sent to be built, just before the land is drawn, so the map is drawn there
    @Inject(method = "renderLevel", at = @At(value = "INVOKE", shift = At.Shift.AFTER,
            target = "Lnet/minecraft/client/renderer/LevelRenderer;compileChunks(Lnet/minecraft/client/Camera;)V"))
    private void honeydusk$sunMap(CallbackInfo info) {
        Timing.mark(Timing.CAST);
        SunShadows.update((LevelRenderer) (Object) this, chunkRenderDispatcher);
        Timing.mark(Timing.CASTED);
    }

    @Redirect(method = "compileChunks", require = 1, at = @At(value = "FIELD", opcode = 180,
            target = "Lnet/minecraft/client/renderer/LevelRenderer;renderChunksInFrustum:Lit/unimi/dsi/fastutil/objects/ObjectArrayList;"))
    private ObjectArrayList<LevelRenderer.RenderChunkInfo> honeydusk$unseen(LevelRenderer renderer) {
        return honeydusk.compat.Visible.infos(SunShadows.withUnseen(honeydusk.compat.Visible.SECTIONS), honeydusk$COMPILED);
    }
}
