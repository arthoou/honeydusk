package honeydusk.mixin;

import com.mojang.blaze3d.vertex.BufferBuilder;
import honeydusk.compat.FluidOutput;
import java.util.Map;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.SectionBufferBuilderPack;
import honeydusk.compat.ChunkSectionLayer;
import net.minecraft.client.renderer.chunk.SectionCompiler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

// keeps the builders of the section being compiled where a fluid can reach any layer of them. The game asks for the layer of a
// fluid right before it is drawn, which hands over the builders on every loader whatever else compile keeps.
@Mixin(SectionCompiler.class)
abstract class FluidLayersMixin {
    @Shadow private BufferBuilder getOrBeginLayer(Map<RenderType, BufferBuilder> builders, SectionBufferBuilderPack pack, RenderType layer) {
        throw new AssertionError();
    }

    @Inject(method = "getOrBeginLayer", at = @At("HEAD"), require = 1)
    private void honeydusk$builders(Map<RenderType, BufferBuilder> builders, SectionBufferBuilderPack pack, RenderType layer,
                                    CallbackInfoReturnable<BufferBuilder> result) {
        if (FluidOutput.KEPT.get() == builders) return;
        FluidOutput.KEPT.set(builders);
        FluidOutput.CURRENT.set(asked -> getOrBeginLayer(builders, pack, asked.renderType()));
    }

    @Inject(method = "compile*", at = @At("RETURN"))
    private void honeydusk$done(CallbackInfoReturnable<SectionCompiler.Results> result) {
        FluidOutput.CURRENT.remove();
        FluidOutput.KEPT.remove();
    }
}
