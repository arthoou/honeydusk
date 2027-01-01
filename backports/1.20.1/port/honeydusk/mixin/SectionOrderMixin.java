package honeydusk.mixin;

import honeydusk.compat.CompiledSectionFacts;

import honeydusk.compat.SectionMeshes;

import honeydusk.compat.SectionBufferOwner;

import com.mojang.blaze3d.vertex.VertexBuffer;
import honeydusk.compat.ChunkSectionLayer;
import honeydusk.compat.Land;
import honeydusk.render.MeshOrder;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.chunk.SectionRenderDispatcher;
import net.minecraft.client.renderer.chunk.SectionRenderDispatcher.CompiledSection;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

// What is on screen gives way only to a mesh asked for later, and every mesh that gives way, or that never comes on screen,
// lets go of its place in the shared buffers.
@Mixin(SectionRenderDispatcher.RenderSection.class)
abstract class SectionOrderMixin implements SectionMeshes {
    @Shadow @Final public AtomicReference<CompiledSection> compiled;
    @Shadow @Final private Map<RenderType, VertexBuffer> buffers;
    @Unique private long honeydusk$shown;
    @Unique private final List<CompiledSection> honeydusk$pending = new ArrayList<>();

    @Shadow public abstract CompiledSection getCompiled();

    @Inject(require = 1, method = "<init>", at = @At("RETURN"))
    private void honeydusk$owned(CallbackInfo info) {
        var self = (SectionRenderDispatcher.RenderSection) (Object) this;
        buffers.forEach((type, buffer) -> ((SectionBufferOwner) buffer).honeydusk$owner(self, ChunkSectionLayer.of(type)));
    }

    @Unique
    private static boolean honeydusk$real(CompiledSection mesh) { return mesh != CompiledSection.UNCOMPILED && mesh != CompiledSection.EMPTY; }

    @Unique
    private static long honeydusk$asked(CompiledSection mesh) { return ((MeshOrder) mesh).honeydusk$asked(); }

    @Override
    public void honeydusk$pending(CompiledSection mesh) {
        synchronized (honeydusk$pending) {
            if (!honeydusk$pending.contains(mesh) && compiled.get() != mesh) honeydusk$pending.add(mesh);
        }
    }

    @Inject(require = 1, method = "setCompiled", at = @At("HEAD"), cancellable = true)
    private void honeydusk$latest(CompiledSection mesh, CallbackInfo info) {
        synchronized (honeydusk$pending) {
            if (honeydusk$real(mesh)) {
                long asked = honeydusk$asked(mesh);
                honeydusk$pending.remove(mesh);
                if (asked < honeydusk$shown) {
                    Land.dropLater(mesh);
                    info.cancel();
                    return;
                }
                honeydusk$shown = asked;
                // builds asked for before this one will not be shown; later ones may still be
                honeydusk$pending.removeIf(older -> {
                    if (honeydusk$asked(older) >= asked) return false;
                    Land.dropLater(older);
                    return true;
                });
            }
            var old = compiled.get();
            if (old != mesh && honeydusk$real(old)) Land.dropLater(old);
        }
    }

    // a section that moves elsewhere or is let go takes nothing that was asked for before
    @Inject(require = 1, method = "reset", at = @At("HEAD"))
    private void honeydusk$afresh(CallbackInfo info) {
        if (honeydusk$pending == null || compiled == null) return;
        synchronized (honeydusk$pending) {
            honeydusk$shown = MeshOrder.ASKED.incrementAndGet();
            var old = compiled.get();
            if (honeydusk$real(old)) Land.dropLater(old);
            honeydusk$pending.forEach(Land::dropLater);
            honeydusk$pending.clear();
        }
    }

    // the translucent faces are being put in order again until that task is done
    @Inject(require = 1, method = "resortTransparency", at = @At("RETURN"))
    private void honeydusk$sorting(RenderType type, SectionRenderDispatcher dispatcher, CallbackInfoReturnable<Boolean> info) {
        if (info.getReturnValueZ()) ((CompiledSectionFacts) getCompiled()).honeydusk$sorting(true);
    }
}
