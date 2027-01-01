package honeydusk.mixin;

import com.mojang.blaze3d.buffers.GpuBufferSlice;
import com.mojang.blaze3d.resource.GraphicsResourceAllocator;
import honeydusk.compat.GameRenderState;
import net.minecraft.client.Camera;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.renderer.LevelRenderer;
import org.joml.Matrix4f;
import org.joml.Vector4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// keeps what 26.1 holds in its state of the frame
@Mixin(LevelRenderer.class)
abstract class FrameStateMixin {
    @Inject(method = "renderLevel", at = @At("HEAD"))
    private void honeydusk$frame(GraphicsResourceAllocator pool, DeltaTracker delta, boolean outline, Camera camera, Matrix4f view, Matrix4f projection,
                                 Matrix4f culling, GpuBufferSlice fog, Vector4f fogColor, boolean sky, CallbackInfo info) {
        GameRenderState.frame(camera, view, projection);
    }
}
