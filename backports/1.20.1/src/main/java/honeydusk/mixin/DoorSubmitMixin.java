package honeydusk.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import honeydusk.visuals.Doors;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.RenderBuffers;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Slice;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// swinging doors are drawn beside the chests and signs, before the game closes its batch of solid blocks
@Mixin(LevelRenderer.class)
abstract class DoorSubmitMixin {
    @Shadow @Final private RenderBuffers renderBuffers;

    @Inject(method = "renderLevel", at = @At(value = "INVOKE", ordinal = 0,
            target = "Lnet/minecraft/client/renderer/MultiBufferSource$BufferSource;endBatch(Lnet/minecraft/client/renderer/RenderType;)V", shift = At.Shift.BEFORE),
            slice = @Slice(from = @At(value = "INVOKE_STRING", target = "Lnet/minecraft/util/profiling/ProfilerFiller;popPush(Ljava/lang/String;)V", args = "ldc=blockentities")))
    private void honeydusk$doors(CallbackInfo info) {
        var camera = Minecraft.getInstance().gameRenderer.getMainCamera();
        Doors.submit(new PoseStack(), renderBuffers.bufferSource(), camera.getPosition());
    }
}
