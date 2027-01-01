package honeydusk.mixin.neoforge;

import com.mojang.blaze3d.vertex.VertexSorting;
import java.util.List;
import net.minecraft.client.renderer.SectionBufferBuilderPack;
import net.minecraft.client.renderer.chunk.RenderSectionRegion;
import net.minecraft.client.renderer.chunk.SectionCompiler;
import net.minecraft.core.SectionPos;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import honeydusk.Platform;
import honeydusk.render.FarLeaves;
import honeydusk.render.TranslucentFaces;
import honeydusk.shader.PlantSway;
import honeydusk.shader.WindMarks;

@Mixin(SectionCompiler.class)
// the forms of these methods that NeoForge has beside the game's own; Mixins applies this only on NeoForge
abstract class SectionCompilerNeoForgeMixin {
    private static final String COMPILE = "compile(Lnet/minecraft/core/SectionPos;Lnet/minecraft/client/renderer/chunk/RenderSectionRegion;"
            + "Lcom/mojang/blaze3d/vertex/VertexSorting;Lnet/minecraft/client/renderer/SectionBufferBuilderPack;";
    private static final String RESULTS = ")Lnet/minecraft/client/renderer/chunk/SectionCompiler$Results;";

    @Inject(method = COMPILE + "Ljava/util/List;" + RESULTS, at = @At("RETURN"), require = 0)
    private void honeydusk$colourWithAdditions(SectionPos section, RenderSectionRegion region, VertexSorting sorting,
                                             SectionBufferBuilderPack buffers, List<?> additions,
                                             CallbackInfoReturnable<SectionCompiler.Results> results) {
        honeydusk.render.SectionMarks.finish(section, region, results.getReturnValue());
    }
}
