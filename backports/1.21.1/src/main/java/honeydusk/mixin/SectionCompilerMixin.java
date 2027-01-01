package honeydusk.mixin;

import com.mojang.blaze3d.vertex.VertexSorting;
import java.util.List;
import net.minecraft.client.renderer.SectionBufferBuilderPack;
import net.minecraft.client.renderer.chunk.RenderChunkRegion;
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
abstract class SectionCompilerMixin {
    private static final String COMPILE = "compile(Lnet/minecraft/core/SectionPos;Lnet/minecraft/client/renderer/chunk/RenderChunkRegion;"
            + "Lcom/mojang/blaze3d/vertex/VertexSorting;Lnet/minecraft/client/renderer/SectionBufferBuilderPack;";
    private static final String RESULTS = ")Lnet/minecraft/client/renderer/chunk/SectionCompiler$Results;";

    @Inject(method = "compile*", at = @At("HEAD"))
    private void honeydusk$building(CallbackInfoReturnable<SectionCompiler.Results> results, @com.llamalad7.mixinextras.sugar.Local(argsOnly = true) SectionPos section,
                                    @com.llamalad7.mixinextras.sugar.Local(argsOnly = true) RenderChunkRegion region) {
        ((honeydusk.render.BuriedBlocks) region).honeydusk$building(section);
    }

    @Inject(method = COMPILE + RESULTS, at = @At("RETURN"))
    private void honeydusk$colour(SectionPos section, RenderChunkRegion region, VertexSorting sorting,
                                SectionBufferBuilderPack buffers, CallbackInfoReturnable<SectionCompiler.Results> results) {
        // on NeoForge this form only passes the work on to the one below
        if (!Platform.NEOFORGE) honeydusk.render.SectionMarks.finish(section, region, results.getReturnValue());
    }

}