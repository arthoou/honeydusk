package honeydusk.mixin;

import honeydusk.render.SectionSight;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.ViewArea;
import net.minecraft.client.renderer.chunk.ChunkRenderDispatcher;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LevelRenderer.class)
abstract class SectionSightMixin {
    @Shadow private ViewArea viewArea;

    @Inject(require = 1, method = "setupRender", at = @At("HEAD"))
    private void honeydusk$found(CallbackInfo info) { SectionSight.take((LevelRenderer) (Object) this, viewArea); }

    @Redirect(require = 1, method = "updateRenderChunks", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/chunk/ChunkRenderDispatcher$RenderChunk;getCompiledChunk()Lnet/minecraft/client/renderer/chunk/ChunkRenderDispatcher$CompiledChunk;"))
    private ChunkRenderDispatcher.CompiledChunk honeydusk$sight(ChunkRenderDispatcher.RenderChunk section) { return SectionSight.of(section); }
}
