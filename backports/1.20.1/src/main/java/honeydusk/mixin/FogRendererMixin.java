package honeydusk.mixin;

import com.mojang.blaze3d.systems.RenderSystem;
import honeydusk.compat.GameRenderState;
import honeydusk.compat.state.FogData;
import honeydusk.render.FogReach;
import honeydusk.visuals.Atmosphere;
import honeydusk.visuals.WaterAir;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.FogRenderer;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.material.FogType;
import org.joml.Vector3f;
import org.joml.Vector4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// The fog of 1.21.1 is one fade from a start to an end; from 1.21.6 on it is two, one of the air or water the camera is in
// and one of the distance the land is seen to, and Honeydusk works on those. Here they are worked out as 1.21.11 works
// them out, Honeydusk's haze, edge and murk laid over them, and the result handed to honeydusk.gpu's fog block.
@Mixin(FogRenderer.class)
abstract class FogRendererMixin {
    // how much the rain draws the air's fog in, eased as 1.21.11 eases it
    @Unique private static float honeydusk$rain;
    @Unique private static long honeydusk$rainAt;

    @Inject(method = "setupFog", at = @At("RETURN"))
    private static void honeydusk$reach(Camera camera, FogRenderer.FogMode mode, float renderDistance, boolean thick, float partialTick, CallbackInfo info) {
        var game = Minecraft.getInstance();
        var level = game.level;
        if (level == null || !Atmosphere.ready()) {
            GameRenderState.fog(null, new Vector4f());
            // the land's shader still mixes its haze in: the game's own fog, as 1.21.11 hands it over
            FogReach.plain(RenderSystem.getShaderFogStart(), RenderSystem.getShaderFogEnd(),
                    RenderSystem.getShaderFogShape() == com.mojang.blaze3d.shaders.FogShape.CYLINDER, RenderSystem.getShaderFogColor());
            return;
        }
        var fog = new FogData();
        var type = camera.getFluidInCamera();
        boolean blind = camera.getEntity() instanceof LivingEntity viewer && (viewer.hasEffect(MobEffects.BLINDNESS) || viewer.hasEffect(MobEffects.DARKNESS));
        float plainStart = RenderSystem.getShaderFogStart(), plainEnd = RenderSystem.getShaderFogEnd();
        boolean air = type == FogType.NONE && !blind && !thick;
        if (air) {
            float rain = honeydusk$rainFog(camera, level, partialTick);
            fog.environmentalStart = -160.0f * rain;
            fog.environmentalEnd = Math.max(96.0f, 1024.0f - 256.0f * rain);
            fog.skyEnd = Math.min(renderDistance, 512.0f);
            fog.cloudEnd = honeydusk.compat.CloudRenderer.cloudRange() * 16.0f;
            if (game.gui.getBossOverlay().shouldCreateWorldFog()) {
                fog.environmentalStart = Math.min(fog.environmentalStart, 10.0f);
                fog.environmentalEnd = Math.min(fog.environmentalEnd, 96.0f);
                fog.skyEnd = fog.cloudEnd = fog.environmentalEnd;
            }
        } else {
            // water, lava, powder snow, blindness and the thick fog of the Nether: 1.21.1's own reach is the same as 1.21.11's
            fog.environmentalStart = plainStart;
            fog.environmentalEnd = plainEnd;
            fog.skyEnd = fog.cloudEnd = plainEnd;
        }
        float distance = game.options.getEffectiveRenderDistance() * 16.0f, fade = Mth.clamp(distance / 10.0f, 4.0f, 64.0f);
        fog.renderDistanceStart = distance - fade;
        fog.renderDistanceEnd = distance;
        if (!honeydusk.visuals.DistantHorizonsFog.installed()) {
            if (air) {
                fog.environmentalStart = Atmosphere.hazeStart(distance, fog.environmentalStart, fog.environmentalEnd);
                fog.environmentalEnd = Atmosphere.hazeEnd(distance, fog.environmentalEnd);
            }
            fog.renderDistanceStart = Atmosphere.edgeStart(fog.renderDistanceStart, fog.renderDistanceEnd);
        }
        if (type == FogType.WATER) {
            float start = WaterAir.start();
            if (start >= 0.0f) {
                fog.environmentalEnd *= WaterAir.reach();
                fog.environmentalStart = fog.environmentalEnd * start;
            }
        }
        float[] color = RenderSystem.getShaderFogColor();
        var shade = new Vector4f(color[0], color[1], color[2], color[3]);
        GameRenderState.fog(fog, shade);
        FogReach.update(fog);
        // the sky's disc keeps the game's own fade, from the eye out to the edge of sight, which melts it into the horizon;
        // the land's fade, which starts close to that edge, would draw a line across the sky
        if (mode == FogRenderer.FogMode.FOG_SKY) return;
        // the game's own shaders of 1.21.1 know one fade: the nearer of the two
        boolean byAir = fog.environmentalEnd < fog.renderDistanceEnd;
        RenderSystem.setShaderFogStart(byAir ? fog.environmentalStart : fog.renderDistanceStart);
        RenderSystem.setShaderFogEnd(byAir ? fog.environmentalEnd : fog.renderDistanceEnd);
        RenderSystem.setShaderFogShape(byAir ? com.mojang.blaze3d.shaders.FogShape.SPHERE : com.mojang.blaze3d.shaders.FogShape.CYLINDER);
        honeydusk.gpu.Gpu.setGameFog(fog, shade);
    }

    @Unique
    private static float honeydusk$rainFog(Camera camera, ClientLevel level, float partialTick) {
        var at = camera.getBlockPosition();
        boolean wet = level.getBiome(at).value().getPrecipitationAt(at) != Biome.Precipitation.NONE;
        float target = wet ? level.getRainLevel(partialTick) : 0.0f;
        long now = net.minecraft.Util.getMillis();
        float seconds = honeydusk$rainAt == 0L ? 1.0f : Math.min(0.25f, (now - honeydusk$rainAt) / 1000.0f);
        honeydusk$rainAt = now;
        honeydusk$rain = net.minecraft.util.Mth.clamp(honeydusk$rain + (target - honeydusk$rain) * Math.min(1.0f, seconds * 2.0f), 0.0f, 1.0f);
        return honeydusk$rain;
    }

    // the colour of the air's fog and of the water's, as Honeydusk tints them
    @Inject(method = "setupColor", at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/systems/RenderSystem;clearColor(FFFF)V"))
    private static void honeydusk$color(Camera camera, float partialTick, ClientLevel level, int renderDistance, float darken, CallbackInfo info) {
        if (!Atmosphere.ready()) return;
        var plain = new Vector3f(FogColorAccess.honeydusk$red(), FogColorAccess.honeydusk$green(), FogColorAccess.honeydusk$blue());
        var type = camera.getFluidInCamera();
        org.joml.Vector3fc mixed = type == FogType.NONE ? Atmosphere.fog(plain) : type == FogType.WATER ? WaterAir.color(plain, partialTick) : plain;
        if (mixed == plain) return;
        FogColorAccess.honeydusk$red(mixed.x());
        FogColorAccess.honeydusk$green(mixed.y());
        FogColorAccess.honeydusk$blue(mixed.z());
        RenderSystem.setShaderFogColor(mixed.x(), mixed.y(), mixed.z());
    }

    // the screen is cleared to the fog's colour as Honeydusk tints it, as 1.21.11 clears it: the game's own, darker one would
    // show as a straight line where the sky's disc melts into the fog at the horizon
    @Redirect(method = "setupColor", at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/systems/RenderSystem;clearColor(FFFF)V"))
    private static void honeydusk$clear(float red, float green, float blue, float alpha) {
        RenderSystem.clearColor(FogColorAccess.honeydusk$red(), FogColorAccess.honeydusk$green(), FogColorAccess.honeydusk$blue(), alpha);
    }

    @Redirect(require = 0, method = "setupColor", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/player/LocalPlayer;getWaterVision()F"))
    private static float honeydusk$sight(LocalPlayer player) { return WaterAir.sight(player.getWaterVision()); }
}
