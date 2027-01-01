package honeydusk.mixin;

import honeydusk.Platform;
import honeydusk.compat.RebuildChunk;
import honeydusk.light.LampTints;
import net.minecraft.client.renderer.ChunkBufferBuilderPack;
import net.minecraft.client.renderer.chunk.ChunkRenderDispatcher;
import net.minecraft.core.SectionPos;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

// 1.20.1 builds a section in RebuildTask.compile, where 1.21.1 has SectionCompiler.compile
@Mixin(targets = "net.minecraft.client.renderer.chunk.ChunkRenderDispatcher$RenderChunk$RebuildTask")
abstract class SectionCompilerMixin {
    @Inject(require = 1, method = "compile", at = @At("HEAD"))
    private void honeydusk$building(float x, float y, float z, ChunkBufferBuilderPack buffers,
                                    CallbackInfoReturnable<ChunkRenderDispatcher.RenderChunk.RebuildTask.CompileResults> results) {
        var task = (RebuildChunk) this;
        SectionPos section = task.honeydusk$section();
        if (task.honeydusk$region() != null) ((honeydusk.render.BuriedBlocks) task.honeydusk$region()).honeydusk$building(section);
        LampTints.begin(section);
    }

    @Inject(require = 1, method = "compile", at = @At("RETURN"))
    private void honeydusk$colour(float x, float y, float z, ChunkBufferBuilderPack buffers,
                                  CallbackInfoReturnable<ChunkRenderDispatcher.RenderChunk.RebuildTask.CompileResults> results) {
        LampTints.end();
        var task = (RebuildChunk) this;
        if (task.honeydusk$region() != null) honeydusk.render.SectionMarks.finish(task.honeydusk$section(), task.honeydusk$region(), results.getReturnValue());
    }
}
