package honeydusk.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import honeydusk.compat.ARGB;
import honeydusk.compat.CloudRenderer;
import net.minecraft.client.CloudStatus;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// the clouds of 1.21.1 give way to honeydusk.compat.CloudRenderer, which draws them as later versions do with Honeydusk's
// changes in them
@Mixin(LevelRenderer.class)
abstract class CloudsLevelMixin {
    @Shadow private int ticks;
    @Shadow private ClientLevel level;

    @Inject(method = "renderClouds", at = @At("HEAD"), cancellable = true)
    private void honeydusk$clouds(PoseStack pose, Matrix4f view, Matrix4f projection, float partialTick, double x, double y, double z, CallbackInfo info) {
        info.cancel();
        var status = Minecraft.getInstance().options.getCloudsType();
        if (status == CloudStatus.OFF || level == null) return;
        float height = level.effects().getCloudHeight();
        if (Float.isNaN(height)) return;
        Vec3 color = level.getCloudColor(partialTick);
        // Unlike renderSky, renderClouds runs inside LevelRenderer's rotated model-view stack.
        CloudRenderer.main().render(ARGB.colorFromFloat(0.8f, (float) color.x, (float) color.y, (float) color.z), status,
                height + 0.33f, new Vec3(x, y, z), ticks, partialTick);
    }
}
