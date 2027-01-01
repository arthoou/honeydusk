package honeydusk.mixin;

import honeydusk.render.WeatherColumns;
import honeydusk.visuals.Rainfall;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.biome.Biome;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// 1.21.1 draws the weather column by column: Honeydusk's rain may stand in for all of it, or for the rain alone, and it says
// itself which columns have rain or snow
@Mixin(LevelRenderer.class)
abstract class WeatherMixin {
    @Inject(method = "renderSnowAndRain", at = @At("HEAD"), cancellable = true)
    private void honeydusk$alone(LightTexture light, float partialTick, double x, double y, double z, CallbackInfo info) {
        var level = Minecraft.getInstance().level;
        if (level != null && Rainfall.alone(level)) info.cancel();
    }

    @Redirect(method = "renderSnowAndRain", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/biome/Biome;getPrecipitationAt(Lnet/minecraft/core/BlockPos;)Lnet/minecraft/world/level/biome/Biome$Precipitation;"))
    private Biome.Precipitation honeydusk$falls(Biome biome, BlockPos place) {
        var level = Minecraft.getInstance().level;
        var falls = level == null ? biome.getPrecipitationAt(place) : WeatherColumns.at(level, place);
        // the slanted rain draws its own streaks, so the game draws only the snow
        if (falls == Biome.Precipitation.RAIN && level != null && Rainfall.falls(level) && !honeydusk.photo.PhotoSky.stillRain()) return Biome.Precipitation.NONE;
        return falls;
    }
}
