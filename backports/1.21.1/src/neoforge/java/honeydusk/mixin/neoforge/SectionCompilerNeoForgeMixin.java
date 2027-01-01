package honeydusk.mixin.neoforge;

import com.mojang.blaze3d.vertex.VertexSorting;
import honeydusk.light.LampTints;
import honeydusk.render.SectionMarks;
import java.util.List;
import net.minecraft.client.renderer.SectionBufferBuilderPack;
import net.minecraft.client.renderer.chunk.RenderChunkRegion;
import net.minecraft.client.renderer.chunk.SectionCompiler;
import net.minecraft.core.SectionPos;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

// NeoForge builds sections through the overload with additional geometry, including vanilla-only sections.
@Mixin(SectionCompiler.class)
abstract class SectionCompilerNeoForgeMixin {
    private static final String COMPILE = "compile(Lnet/minecraft/core/SectionPos;Lnet/minecraft/client/renderer/chunk/RenderChunkRegion;"
            + "Lcom/mojang/blaze3d/vertex/VertexSorting;Lnet/minecraft/client/renderer/SectionBufferBuilderPack;"
            + "Ljava/util/List;)Lnet/minecraft/client/renderer/chunk/SectionCompiler$Results;";

    @Inject(method = COMPILE, at = @At("HEAD"))
    private void honeydusk$begin(SectionPos section, RenderChunkRegion region, VertexSorting sorting, SectionBufferBuilderPack buffers,
                                 List<?> additions, CallbackInfoReturnable<SectionCompiler.Results> result) {
        LampTints.begin(section);
    }

    @Inject(method = COMPILE, at = @At("RETURN"))
    private void honeydusk$finish(SectionPos section, RenderChunkRegion region, VertexSorting sorting, SectionBufferBuilderPack buffers,
                                  List<?> additions, CallbackInfoReturnable<SectionCompiler.Results> result) {
        LampTints.end();
        SectionMarks.finish(section, region, result.getReturnValue());
    }
}
