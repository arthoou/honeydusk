package honeydusk.mixin;

import honeydusk.render.LandPace;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

// 1.21.1 reads packets among the render thread's tasks, once a frame
@Mixin(Minecraft.class)
abstract class PacketPaceMixin {
    @Inject(require = 1, method = "runTick", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/Minecraft;runAllTasks()V"))
    private void honeydusk$begin(boolean ticking, CallbackInfo info) { LandPace.begin(); }

    @Inject(require = 1, method = "runTick", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/Minecraft;runAllTasks()V", shift = At.Shift.AFTER))
    private void honeydusk$end(boolean ticking, CallbackInfo info) { if (!LandPace.resting()) LandPace.done(); }

    // the tasks from a chunk on wait for the next frame once this one has read its share
    @Inject(require = 1, method = "shouldRun", at = @At("HEAD"), cancellable = true)
    private void honeydusk$enough(Runnable task, CallbackInfoReturnable<Boolean> info) {
        if (task instanceof LandPace.Waiting waiting && LandPace.rests(waiting)) info.setReturnValue(false);
    }
}
