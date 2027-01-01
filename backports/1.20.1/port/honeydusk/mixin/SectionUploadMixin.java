package honeydusk.mixin;

import honeydusk.compat.SectionUploads;

import honeydusk.compat.SectionMeshes;

import honeydusk.compat.SectionBufferOwner;

import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.VertexBuffer;
import honeydusk.compat.Land;
import java.util.Queue;
import java.util.concurrent.CompletableFuture;
import net.minecraft.client.renderer.chunk.SectionRenderDispatcher;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

// a layer of a mesh that goes to the shared buffers is written there on the render thread, where the game writes its own
@Mixin(SectionRenderDispatcher.class)
abstract class SectionUploadMixin implements SectionUploads {
    @Shadow private volatile boolean closed;
    @Shadow @Final private Queue<Runnable> toUpload;

    @Override
    public CompletableFuture<Void> honeydusk$later(Runnable upload, Runnable instead) {
        if (closed) {
            instead.run();
            return CompletableFuture.completedFuture(null);
        }
        return CompletableFuture.runAsync(upload, toUpload::add);
    }

    @Inject(require = 1, method = "uploadSectionLayer", at = @At("HEAD"), cancellable = true)
    private void honeydusk$shared(MeshData data, VertexBuffer buffer, CallbackInfoReturnable<CompletableFuture<Void>> info) {
        var mesh = Land.building();
        var owner = (SectionBufferOwner) buffer;
        if (mesh == null || !((Land.Mesh) mesh).honeydusk$shared() || owner.honeydusk$layer() == null) return;
        var section = owner.honeydusk$section();
        info.setReturnValue(honeydusk$later(() -> {
            try {
                if (buffer.isInvalid()) return;
                Land.upload(mesh, owner.honeydusk$layer(), data);
                ((SectionMeshes) section).honeydusk$pending(mesh);
            } finally {
                data.close();
            }
        }, data::close));
    }
}
