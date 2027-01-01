package honeydusk.mixin;

import honeydusk.compat.CompiledSectionFacts;

import honeydusk.compat.SectionUploads;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import com.mojang.blaze3d.vertex.VertexBuffer;
import honeydusk.compat.ChunkSectionLayer;
import honeydusk.compat.Land;
import java.util.concurrent.CompletableFuture;
import net.minecraft.client.renderer.chunk.SectionRenderDispatcher;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

// translucent faces put in a new order: the new indices of a shared mesh go to the shared buffers
@Mixin(targets = "net.minecraft.client.renderer.chunk.SectionRenderDispatcher$RenderSection$ResortTransparencyTask")
abstract class ResortTaskMixin {
    @Shadow @Final private SectionRenderDispatcher.CompiledSection compiledSection;

    @WrapOperation(require = 1, method = "doTask", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/chunk/SectionRenderDispatcher;"
            + "uploadSectionIndexBuffer(Lcom/mojang/blaze3d/vertex/ByteBufferBuilder$Result;Lcom/mojang/blaze3d/vertex/VertexBuffer;)Ljava/util/concurrent/CompletableFuture;"))
    private CompletableFuture<Void> honeydusk$indices(SectionRenderDispatcher dispatcher, ByteBufferBuilder.Result result, VertexBuffer buffer,
                                                     Operation<CompletableFuture<Void>> upload) {
        var mesh = compiledSection;
        if (!((Land.Mesh) mesh).honeydusk$shared()) return upload.call(dispatcher, result, buffer);
        return ((SectionUploads) dispatcher).honeydusk$later(() -> {
            try {
                if (!buffer.isInvalid()) Land.indices(mesh, ChunkSectionLayer.TRANSLUCENT, result.byteBuffer());
            } finally {
                result.close();
            }
        }, result::close);
    }

    @Inject(require = 1, method = "doTask", at = @At("RETURN"))
    private void honeydusk$sorted(CallbackInfoReturnable<?> info) { ((CompiledSectionFacts) compiledSection).honeydusk$sorting(false); }

    @Inject(require = 1, method = "cancel", at = @At("HEAD"))
    private void honeydusk$stopped(CallbackInfo info) { ((CompiledSectionFacts) compiledSection).honeydusk$sorting(false); }
}
