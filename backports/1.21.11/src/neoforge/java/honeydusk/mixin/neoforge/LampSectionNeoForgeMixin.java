package honeydusk.mixin.neoforge;

import com.mojang.blaze3d.vertex.VertexSorting;
import java.util.List;
import net.minecraft.client.renderer.SectionBufferBuilderPack;
import net.minecraft.client.renderer.chunk.RenderSectionRegion;
import net.minecraft.client.renderer.chunk.SectionCompiler;
import net.minecraft.core.SectionPos;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import honeydusk.light.LampTints;

@Mixin(SectionCompiler.class)
// the forms of these methods that NeoForge has beside the game's own; Mixins applies this only on NeoForge
abstract class LampSectionNeoForgeMixin {
    private static final String COMPILE = "compile(Lnet/minecraft/core/SectionPos;Lnet/minecraft/client/renderer/chunk/RenderSectionRegion;"
            + "Lcom/mojang/blaze3d/vertex/VertexSorting;Lnet/minecraft/client/renderer/SectionBufferBuilderPack;";
    private static final String RESULTS = ")Lnet/minecraft/client/renderer/chunk/SectionCompiler$Results;";

    @Inject(require = 0, method = COMPILE + "Ljava/util/List;" + RESULTS, at = @At("HEAD"))
    private void honeydusk$beginWithAdditions(SectionPos section, RenderSectionRegion region, VertexSorting sorting, SectionBufferBuilderPack buffers,
                                            List<?> additions, CallbackInfoReturnable<SectionCompiler.Results> results) {
        LampTints.begin(section);
    }
}
