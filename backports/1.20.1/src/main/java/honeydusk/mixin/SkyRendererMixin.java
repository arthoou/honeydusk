package honeydusk.mixin;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexBuffer;
import honeydusk.HoneyduskOptions;
import honeydusk.compat.ARGB;
import honeydusk.compat.GameRenderState;
import honeydusk.gpu.Gpu;
import honeydusk.gpu.RenderPass;
import honeydusk.render.SkySight;
import honeydusk.visuals.Atmosphere;
import honeydusk.visuals.EndFlash;
import honeydusk.visuals.EndSky;
import honeydusk.visuals.NightLights;
import honeydusk.visuals.NightSky;
import honeydusk.visuals.SkyDome;
import java.util.OptionalDouble;
import java.util.OptionalInt;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.DimensionSpecialEffects;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// The sky of 1.21.1 is drawn in one method of the level renderer: Honeydusk takes the same places in it that it takes in the
// sky renderer of later versions. The sky's values come from honeydusk.compat.GameRenderState, as Honeydusk changed them.
@Mixin(value = LevelRenderer.class, priority = 900)
abstract class SkyRendererMixin {
    // the turn of the view, which Honeydusk's own passes take in the model view the way later versions hand it to them
    @Unique private static final Matrix4f honeydusk$view = new Matrix4f();
    @Unique private static boolean honeydusk$asked;

    @Inject(method = "renderSky", at = @At("HEAD"))
    private void honeydusk$air(PoseStack pose, Matrix4f projection, float partialTick, Camera camera, boolean foggy, Runnable fog, CallbackInfo info) {
        // 1.20.1 hands over the pose already turned by the view, where 1.21.1 hands over the turn
        honeydusk$view.set(pose.last().pose());
        var level = Minecraft.getInstance().level;
        var state = GameRenderState.get().levelRenderState.skyRenderState;
        Atmosphere.frame(partialTick);
        if (level != null && !EndFlash.asked(level)) EndSky.flare(state.endFlashXAngle, state.endFlashYAngle);
        EndSky.frame(state);
        if (state.skybox != honeydusk.compat.state.SkyRenderState.Skybox.OVERWORLD) return;
        int glow = state.sunriseAndSunsetColor;
        state.rainBrightness = Math.min(state.rainBrightness, Atmosphere.unveiled(Mth.cos(state.sunAngle) > 0.0f ? state.sunAngle : state.moonAngle));
        Atmosphere.sun(ARGB.alphaFloat(glow), state.sunAngle);
        Atmosphere.sunrise(ARGB.redFloat(glow), ARGB.greenFloat(glow), ARGB.blueFloat(glow));
        var sky = Atmosphere.sky(new Vector3f(ARGB.redFloat(state.skyColor), ARGB.greenFloat(state.skyColor), ARGB.blueFloat(state.skyColor)));
        state.skyColor = ARGB.colorFromFloat(1.0f, sky.x(), sky.y(), sky.z());
        SkyDome.take(sky.x(), sky.y(), sky.z(), state.starBrightness, state.rainBrightness, state.moonPhase == null ? 0 : state.moonPhase.index());
        honeydusk$asked = true;
        NightLights.prepare(state);
    }

    @Unique
    private static RenderPass honeydusk$pass(String name) {
        var target = Minecraft.getInstance().getMainRenderTarget();
        return Gpu.device().createCommandEncoder().createRenderPass(() -> name, Gpu.color(target), OptionalInt.empty(), Gpu.depth(target), OptionalDouble.empty());
    }

    // Honeydusk's own sky passes, with the view turned as the game of later versions turns its model view for the sky
    @Unique
    private static void honeydusk$turned(Runnable draw) {
        var transforms = RenderSystem.getModelViewStack();
        transforms.pushPose();
        transforms.mulPoseMatrix(honeydusk$view);
        RenderSystem.applyModelViewMatrix();
        try {
            draw.run();
        } finally {
            transforms.popPose();
            RenderSystem.applyModelViewMatrix();
        }
    }

    // the sky's colour and how much the rain dims the sun, moon and stars are Honeydusk's
    @Redirect(method = "renderSky", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/multiplayer/ClientLevel;getSkyColor(Lnet/minecraft/world/phys/Vec3;F)Lnet/minecraft/world/phys/Vec3;"))
    private Vec3 honeydusk$skyColor(ClientLevel level, Vec3 at, float partialTick) {
        if (!honeydusk$asked) return level.getSkyColor(at, partialTick);
        int color = GameRenderState.get().levelRenderState.skyRenderState.skyColor;
        return new Vec3(ARGB.redFloat(color), ARGB.greenFloat(color), ARGB.blueFloat(color));
    }

    @Redirect(method = "renderSky", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/multiplayer/ClientLevel;getRainLevel(F)F"))
    private float honeydusk$rain(ClientLevel level, float partialTick) {
        return honeydusk$asked ? 1.0f - GameRenderState.get().levelRenderState.skyRenderState.rainBrightness : level.getRainLevel(partialTick);
    }

    // the sky's disc, the stars and the dark disc under the horizon, in this order
    @Redirect(method = "renderSky", at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/vertex/VertexBuffer;drawWithShader(Lorg/joml/Matrix4f;Lorg/joml/Matrix4f;Lnet/minecraft/client/renderer/ShaderInstance;)V", ordinal = 0))
    private void honeydusk$dome(VertexBuffer disc, Matrix4f view, Matrix4f projection, ShaderInstance shader) {
        if (SkySight.unseen()) return;
        SkyDome.prepare();
        if (!SkyDome.ready(view)) {
            disc.drawWithShader(view, projection, shader);
            return;
        }
        try (var pass = honeydusk$pass("Honeydusk sky")) {
            SkyDome.behind(pass);
        }
        // Vanilla still has the sun, moon and stars to draw without writing to the depth buffer.
        RenderSystem.depthMask(false);
    }

    @Redirect(method = "renderSky", at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/vertex/VertexBuffer;drawWithShader(Lorg/joml/Matrix4f;Lorg/joml/Matrix4f;Lnet/minecraft/client/renderer/ShaderInstance;)V", ordinal = 1))
    private void honeydusk$stars(VertexBuffer stars, Matrix4f view, Matrix4f projection, ShaderInstance shader) {
        if (SkySight.unseen()) return;
        if (!HoneyduskOptions.starrySky()) {
            stars.drawWithShader(view, projection, shader);
            return;
        }
        // the brightness the game just set for the stars, the rain's share in it
        float brightness = RenderSystem.getShaderColor()[0];
        var pose = new PoseStack();
        pose.last().pose().set(view);
        // the stars' pose already holds the view's turn
        NightSky.place(brightness, pose);
        try (var pass = honeydusk$pass("Honeydusk stars")) {
            NightSky.renderStars(pass);
        }
    }

    @Redirect(method = "renderSky", at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/vertex/VertexBuffer;drawWithShader(Lorg/joml/Matrix4f;Lorg/joml/Matrix4f;Lnet/minecraft/client/renderer/ShaderInstance;)V", ordinal = 2))
    private void honeydusk$darkDisc(VertexBuffer dark, Matrix4f view, Matrix4f projection, ShaderInstance shader) {
        // the dome closes the sky under the land itself
        if (SkySight.unseen() || SkyDome.shown()) return;
        dark.drawWithShader(view, projection, shader);
    }

    // the glow of the low sun is in the dome
    @Redirect(method = "renderSky", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/DimensionSpecialEffects;getSunriseColor(FF)[F"))
    private float[] honeydusk$sunrise(DimensionSpecialEffects effects, float time, float partialTick) {
        return SkySight.unseen() || SkyDome.shown() ? null : effects.getSunriseColor(time, partialTick);
    }

    // the sun and the moon: the night's lights are made ready before them and drawn once the stars are out
    @Redirect(method = "renderSky", at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/vertex/BufferUploader;drawWithShader(Lcom/mojang/blaze3d/vertex/BufferBuilder$RenderedBuffer;)V", ordinal = 1))
    private void honeydusk$sun(BufferBuilder.RenderedBuffer sun) {
        // 1.20.1 turns the sun and the moon in their own vertices, not in the model view: the night's lights take the view's turn here
        if (honeydusk$asked) honeydusk$turned(NightLights::place);
        if (SkySight.unseen()) sun.release();
        else BufferUploader.drawWithShader(sun);
    }

    @Redirect(method = "renderSky", at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/vertex/BufferUploader;drawWithShader(Lcom/mojang/blaze3d/vertex/BufferBuilder$RenderedBuffer;)V", ordinal = 2))
    private void honeydusk$moon(BufferBuilder.RenderedBuffer moon) {
        if (SkySight.unseen()) moon.release();
        else BufferUploader.drawWithShader(moon);
    }

    @Inject(method = "renderSky", at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/systems/RenderSystem;disableBlend()V", ordinal = 0))
    private void honeydusk$lights(PoseStack pose, Matrix4f projection, float partialTick, Camera camera, boolean foggy, Runnable fog, CallbackInfo info) {
        if (!honeydusk$asked || SkySight.unseen() || (!SkyDome.shown() && !NightLights.ready())) return;
        honeydusk$turned(() -> {
            try (var pass = honeydusk$pass("Honeydusk sky lights")) {
                SkyDome.before(pass);
                NightLights.render(pass);
            }
        });
    }

    @Inject(method = "renderSky", at = @At("TAIL"))
    private void honeydusk$done(CallbackInfo info) { honeydusk$asked = false; }

    @Inject(method = "renderEndSky", at = @At("HEAD"), cancellable = true)
    private void honeydusk$endSky(PoseStack pose, CallbackInfo info) {
        SkyDome.prepare();
        // the End's sky takes the model view it is drawn in, with the view's turn in it
        boolean[] ready = {false};
        honeydusk$turned(() -> ready[0] = EndSky.ready());
        if (!ready[0]) return;
        honeydusk$turned(() -> {
            try (var pass = honeydusk$pass("Honeydusk End sky")) {
                EndSky.render(pass);
            }
        });
        info.cancel();
    }
}
