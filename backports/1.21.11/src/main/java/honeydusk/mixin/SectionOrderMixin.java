package honeydusk.mixin;

import honeydusk.render.MeshOrder;
import honeydusk.render.SectionOrder;
import java.util.concurrent.atomic.AtomicReference;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.chunk.SectionMesh;
import net.minecraft.client.renderer.chunk.SectionRenderDispatcher;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// builds end and upload in any order, on several threads, and a mesh asked for before the one shown is never shown.
// 1.21.11 swaps the mesh in setSectionMesh, so a late one is turned away there and closed as the game closes old ones.
@Mixin(SectionRenderDispatcher.RenderSection.class)
abstract class SectionOrderMixin implements SectionOrder {
    @Shadow @Final public AtomicReference<SectionMesh> sectionMesh;
    @Unique private long honeydusk$shown;

    @Shadow abstract void setSectionMesh(SectionMesh mesh);

    @Override public SectionMesh honeydusk$show(SectionMesh mesh, long asked) {
        var old = sectionMesh.get();
        setSectionMesh(mesh);
        return old;
    }

    @Inject(require = 1, method = "setSectionMesh", at = @At("HEAD"), cancellable = true)
    private void honeydusk$latest(SectionMesh mesh, CallbackInfo info) {
        if (!(mesh instanceof MeshOrder ordered)) return;
        synchronized (sectionMesh) {
            long asked = ordered.honeydusk$asked();
            if (asked >= honeydusk$shown) {
                honeydusk$shown = asked;
                return;
            }
        }
        var dispatcher = Minecraft.getInstance().levelRenderer.getSectionRenderDispatcher();
        if (dispatcher != null) ((SectionDispatcherAccess) dispatcher).honeydusk$toClose().add(mesh);
        info.cancel();
    }

    // a section that moves elsewhere takes nothing that was asked for before
    @Inject(require = 1, method = "reset", at = @At("HEAD"))
    private void honeydusk$afresh(CallbackInfo info) {
        synchronized (sectionMesh) {
            honeydusk$shown = MeshOrder.ASKED.incrementAndGet();
        }
    }
}
