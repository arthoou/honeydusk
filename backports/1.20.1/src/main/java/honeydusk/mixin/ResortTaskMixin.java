package honeydusk.mixin;

import honeydusk.compat.CompiledSectionFacts;

import honeydusk.compat.SectionUploads;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.VertexBuffer;
import honeydusk.compat.ChunkSectionLayer;
import honeydusk.compat.Land;
import java.util.concurrent.CompletableFuture;
import net.minecraft.client.renderer.chunk.ChunkRenderDispatcher;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

// translucent faces put in a new order: the new indices of a shared mesh go to the shared buffers
@Mixin(targets = "net.minecraft.client.renderer.chunk.ChunkRenderDispatcher$RenderChunk$ResortTransparencyTask")
abstract class ResortTaskMixin {
    @Shadow @Final private ChunkRenderDispatcher.CompiledChunk compiledChunk;

    @WrapOperation(require = 1, method = "doTask", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/chunk/ChunkRenderDispatcher;"
            + "uploadChunkLayer(Lcom/mojang/blaze3d/vertex/BufferBuilder$RenderedBuffer;Lcom/mojang/blaze3d/vertex/VertexBuffer;)Ljava/util/concurrent/CompletableFuture;"))
    private CompletableFuture<Void> honeydusk$indices(ChunkRenderDispatcher dispatcher, BufferBuilder.RenderedBuffer result, VertexBuffer buffer,
                                                     Operation<CompletableFuture<Void>> upload) {
        var mesh = compiledChunk;
        if (!((Land.Mesh) mesh).honeydusk$shared()) return upload.call(dispatcher, result, buffer);
        return ((SectionUploads) dispatcher).honeydusk$later(() -> {
            try {
                if (!buffer.isInvalid()) Land.indices(mesh, ChunkSectionLayer.TRANSLUCENT, result.indexBuffer());
            } finally {
                result.release();
            }
        }, result::release);
    }

    @Inject(require = 1, method = "doTask", at = @At("RETURN"))
    private void honeydusk$sorted(CallbackInfoReturnable<?> info) { ((CompiledSectionFacts) compiledChunk).honeydusk$sorting(false); }

    @Inject(require = 1, method = "cancel", at = @At("HEAD"))
    private void honeydusk$stopped(CallbackInfo info) { ((CompiledSectionFacts) compiledChunk).honeydusk$sorting(false); }
}
