package honeydusk.mixin;

import honeydusk.photo.PhotoSky;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

// the time of day of a photo; in 1.21.11 the sky reads it from the day time of the level
@Mixin(Level.class)
abstract class PhotoClockMixin {
    @Inject(method = "getDayTime", at = @At("RETURN"), cancellable = true)
    private void honeydusk$photoTime(CallbackInfoReturnable<Long> ticks) {
        if (!((Object) this instanceof ClientLevel)) return;
        long world = ticks.getReturnValue(), seen = PhotoSky.time(world);
        if (seen != world) ticks.setReturnValue(seen);
    }
}
