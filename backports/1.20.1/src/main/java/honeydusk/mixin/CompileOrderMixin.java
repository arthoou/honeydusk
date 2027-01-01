package honeydusk.mixin;

import honeydusk.compat.CompiledSectionFacts;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import honeydusk.compat.Land;
import honeydusk.render.MeshOrder;
import net.minecraft.client.renderer.chunk.ChunkRenderDispatcher;
import net.minecraft.client.renderer.chunk.ChunkRenderDispatcher;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(targets = "net.minecraft.client.renderer.chunk.ChunkRenderDispatcher$RenderChunk$RebuildTask")
abstract class CompileOrderMixin implements honeydusk.compat.RebuildChunk {
    @org.spongepowered.asm.mixin.Shadow protected net.minecraft.client.renderer.chunk.RenderChunkRegion region;
    @Unique private ChunkRenderDispatcher.RenderChunk honeydusk$chunk;
    @Unique private net.minecraft.client.renderer.chunk.RenderChunkRegion honeydusk$region;

    @Override public ChunkRenderDispatcher.RenderChunk honeydusk$chunk() { return honeydusk$chunk; }
    @Override public net.minecraft.client.renderer.chunk.RenderChunkRegion honeydusk$region() { return honeydusk$region; }

    // the task reaches its section only through the outer instance: it is caught when doTask asks it about its neighbours,
    // before compile takes the region away
    @com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation(require = 1, method = "doTask", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/chunk/ChunkRenderDispatcher$RenderChunk;hasAllNeighbors()Z"))
    private boolean honeydusk$caught(ChunkRenderDispatcher.RenderChunk chunk, com.llamalad7.mixinextras.injector.wrapoperation.Operation<Boolean> neighbours) {
        honeydusk$chunk = chunk;
        honeydusk$region = region;
        return neighbours.call(chunk);
    }
    @Unique private final long honeydusk$asked = MeshOrder.ASKED.incrementAndGet();

    // the mesh is told when its build was asked for and what was built, and its layers are handed on while it is made
    @ModifyExpressionValue(require = 1, method = "doTask", at = @At(value = "NEW", target = "net/minecraft/client/renderer/chunk/ChunkRenderDispatcher$CompiledChunk"))
    private ChunkRenderDispatcher.CompiledChunk honeydusk$made(ChunkRenderDispatcher.CompiledChunk mesh, @Local ChunkRenderDispatcher.RenderChunk.RebuildTask.CompileResults results) {
        ((MeshOrder) mesh).honeydusk$asked(honeydusk$asked);
        ((CompiledSectionFacts) mesh).honeydusk$built(results);
        Land.building(mesh);
        return mesh;
    }

    // 1.20.1 writes the finished build into the section once its layers are sent; the section is asked about it right
    // after, on the render thread that runs the callback, as 1.21.1 asks in setCompiled
    @org.spongepowered.asm.mixin.injection.ModifyArg(require = 1, method = "doTask", at = @At(value = "INVOKE",
            target = "Ljava/util/concurrent/CompletableFuture;handle(Ljava/util/function/BiFunction;)Ljava/util/concurrent/CompletableFuture;"))
    @SuppressWarnings({"rawtypes", "unchecked"})
    private java.util.function.BiFunction honeydusk$kept(java.util.function.BiFunction done) {
        var chunk = honeydusk$chunk;
        if (chunk == null) return done;
        return (list, thrown) -> {
            var before = chunk.compiled.get();
            var result = done.apply(list, thrown);
            var now = chunk.compiled.get();
            if (now != before && now != ChunkRenderDispatcher.CompiledChunk.UNCOMPILED) {
                var keep = (honeydusk.compat.CompiledKeep) chunk;
                if (keep.honeydusk$setting(now, before)) keep.honeydusk$set(now);
                else chunk.compiled.compareAndSet(now, before);
            }
            return result;
        };
    }

    @Inject(require = 1, method = "doTask", at = @At("RETURN"))
    private void honeydusk$made(CallbackInfoReturnable<?> info) { Land.building(null); }
}
