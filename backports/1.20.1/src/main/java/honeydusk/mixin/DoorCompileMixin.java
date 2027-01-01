package honeydusk.mixin;

import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.chunk.RenderRegionCache;
import net.minecraft.client.renderer.chunk.ChunkRenderDispatcher;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;
import honeydusk.visuals.Doors;

// a section a door starts or stops swinging in is built at once, so the door never shows twice
@Mixin(LevelRenderer.class)
abstract class DoorCompileMixin {
    @Shadow private ChunkRenderDispatcher chunkRenderDispatcher;

    @Redirect(method = "compileChunks", require = 1, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/chunk/ChunkRenderDispatcher$RenderChunk;rebuildChunkAsync(Lnet/minecraft/client/renderer/chunk/ChunkRenderDispatcher;Lnet/minecraft/client/renderer/chunk/RenderRegionCache;)V"))
    private void honeydusk$doorsAtOnce(ChunkRenderDispatcher.RenderChunk section, ChunkRenderDispatcher dispatcher, RenderRegionCache cache) {
        if (Doors.urgent(honeydusk.compat.Sections.node(section))) chunkRenderDispatcher.rebuildChunkSync(section, cache);
        else section.rebuildChunkAsync(dispatcher, cache);
    }
}
