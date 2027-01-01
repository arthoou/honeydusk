package honeydusk.mixin;

import honeydusk.render.MeshOrder;
import java.util.Map;
import net.minecraft.client.renderer.chunk.CompiledSectionMesh;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

// a mesh carries the moment its build was asked for, so a later build always wins
@Mixin(targets = "net.minecraft.client.renderer.chunk.SectionRenderDispatcher$RenderSection$RebuildTask")
abstract class CompileOrderMixin {
    @Unique private final long honeydusk$asked = MeshOrder.ASKED.incrementAndGet();

    @ModifyArg(require = 1, method = "doTask", index = 1, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/chunk/SectionRenderDispatcher$RenderSection;upload(Ljava/util/Map;Lnet/minecraft/client/renderer/chunk/CompiledSectionMesh;)Ljava/util/concurrent/CompletableFuture;"))
    private CompiledSectionMesh honeydusk$signed(CompiledSectionMesh mesh) {
        ((MeshOrder) mesh).honeydusk$asked(honeydusk$asked);
        return mesh;
    }
}
