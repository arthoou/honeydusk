package honeydusk.mixin;

import honeydusk.compat.CompiledSectionFacts;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import honeydusk.compat.Land;
import honeydusk.render.MeshOrder;
import net.minecraft.client.renderer.chunk.SectionCompiler;
import net.minecraft.client.renderer.chunk.SectionRenderDispatcher;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(targets = "net.minecraft.client.renderer.chunk.SectionRenderDispatcher$RenderSection$RebuildTask")
abstract class CompileOrderMixin {
    @Unique private final long honeydusk$asked = MeshOrder.ASKED.incrementAndGet();

    // the mesh is told when its build was asked for and what was built, and its layers are handed on while it is made
    @ModifyExpressionValue(require = 1, method = "doTask", at = @At(value = "NEW", target = "net/minecraft/client/renderer/chunk/SectionRenderDispatcher$CompiledSection"))
    private SectionRenderDispatcher.CompiledSection honeydusk$made(SectionRenderDispatcher.CompiledSection mesh, @Local SectionCompiler.Results results) {
        ((MeshOrder) mesh).honeydusk$asked(honeydusk$asked);
        ((CompiledSectionFacts) mesh).honeydusk$built(results);
        Land.building(mesh);
        return mesh;
    }

    @Inject(require = 1, method = "doTask", at = @At("RETURN"))
    private void honeydusk$made(CallbackInfoReturnable<?> info) { Land.building(null); }
}
