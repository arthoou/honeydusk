package honeydusk.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.buffers.GpuBuffer;
import com.mojang.blaze3d.systems.RenderPass;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.VertexFormat;
import honeydusk.compat.Stream;
import java.nio.ByteBuffer;
import net.minecraft.client.renderer.rendertype.RenderType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// the immediate draws stream through rings instead of rewriting one buffer for each (see honeydusk.compat.Stream)
@Mixin(RenderType.class)
abstract class StreamDrawMixin {
    @Inject(method = "draw", at = @At("HEAD"))
    private void honeydusk$begin(MeshData mesh, CallbackInfo info) {
        Stream.begin();
    }

    @WrapOperation(method = "draw", at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/vertex/VertexFormat;uploadImmediateVertexBuffer(Ljava/nio/ByteBuffer;)Lcom/mojang/blaze3d/buffers/GpuBuffer;", remap = false))
    private GpuBuffer honeydusk$vertices(VertexFormat format, ByteBuffer data, Operation<GpuBuffer> plain) {
        return Stream.vertices(format, data, bytes -> plain.call(format, bytes));
    }

    @WrapOperation(method = "draw", at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/vertex/VertexFormat;uploadImmediateIndexBuffer(Ljava/nio/ByteBuffer;)Lcom/mojang/blaze3d/buffers/GpuBuffer;", remap = false))
    private GpuBuffer honeydusk$indices(VertexFormat format, ByteBuffer data, Operation<GpuBuffer> plain) {
        return Stream.indices(data, bytes -> plain.call(format, bytes));
    }

    @WrapOperation(method = "draw", at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/systems/RenderPass;drawIndexed(IIII)V", remap = false))
    private void honeydusk$draw(RenderPass pass, int baseVertex, int firstIndex, int count, int instances, Operation<Void> plain, MeshData mesh) {
        var type = mesh.indexBuffer() == null ? null : mesh.drawState().indexType();
        plain.call(pass, baseVertex + Stream.baseVertex(), firstIndex + (type == null ? 0 : Stream.firstIndex(type)), count, instances);
    }
}
