package honeydusk.compat;

import honeydusk.gpu.GpuBuffer;
import honeydusk.gpu.Std140Builder;
import honeydusk.gpu.RenderPipeline;
import honeydusk.gpu.DepthTestFunction;
import honeydusk.gpu.UniformType;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import honeydusk.HoneyduskOptions;
import honeydusk.mixin.LightTextureAccess;
import honeydusk.visuals.Atmosphere;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.OptionalInt;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.resources.ResourceLocation;
import honeydusk.compat.ARGB;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.level.Level;
import org.joml.Vector3f;

// The lightmap of 26.1, worked out the way that game does and drawn with its formula, so the atmosphere Honeydusk lays over
// it comes out as it does there. 1.21.11 has no block light tint, ambient colour or night vision colour among its
// attributes; 26.1 keeps them the same at every hour and in every biome, so they are its values for each dimension.
public final class Lightmap {
    private static final int BLOCK_LIGHT_TINT = 0xFFD88C, NIGHT_VISION_COLOR = 0x999999;
    private static final int OVERWORLD_AMBIENT = 0x0A0A0A, NETHER_AMBIENT = 0x302821, END_AMBIENT = 0x3F473F;
    // how bright the dark is to a cat's eyes, where the brightness slider ends at 1
    private static final float CAT_EYES = 9.0f;
    private static final int SIZE = 96;

    private static final RenderPipeline PIPELINE = RenderPipeline.builder().withLocation(new ResourceLocation("honeydusk", "pipeline/lightmap"))
            .withVertexShader("core/screenquad").withFragmentShader(new ResourceLocation("honeydusk", "core/lightmap"))
            .withUniform("LightmapInfo", UniformType.UNIFORM_BUFFER).withVertexFormat(honeydusk.gpu.Gpu.EMPTY_FORMAT, VertexFormat.Mode.TRIANGLES)
            .withDepthWrite(false).withDepthTestFunction(DepthTestFunction.NO_DEPTH_TEST).build();
    private static final ByteBuffer DATA = ByteBuffer.allocateDirect(SIZE).order(ByteOrder.nativeOrder());
    private static GpuBuffer info;

    private Lightmap() {}

    // the text of its shader, which goes in with Honeydusk's own shaders
    // the light of a face that gives light of its own, as 1.21.2 and later work it out
    public static int withEmission(int coords, int emission) {
        if (emission == 0) return coords;
        return LightTexture.pack(Math.max(LightTexture.block(coords), emission), Math.max(LightTexture.sky(coords), emission));
    }

    // the light map as a texture the gpu layer binds
    public static honeydusk.gpu.GpuTextureView view() {
        return honeydusk.gpu.Gpu.texture(((honeydusk.mixin.LightTextureAccess) net.minecraft.client.Minecraft.getInstance().gameRenderer.lightTexture()).honeydusk$texture().getId());
    }

    public static String source() {
        try (var in = Lightmap.class.getResourceAsStream("/assets/honeydusk/shaders/core/lightmap.fsh")) {
            return new String(in.readAllBytes(), java.nio.charset.StandardCharsets.UTF_8);
        } catch (java.io.IOException | NullPointerException missing) {
            throw new IllegalStateException("Honeydusk's lightmap shader is missing", missing);
        }
    }

    // true when it drew the lightmap in place of the game
    public static boolean update(LightTexture lights, float partialTick) {
        var access = (LightTextureAccess) lights;
        if (!access.honeydusk$due()) return true;
        var game = Minecraft.getInstance();
        var level = game.level;
        var player = game.player;
        if (level == null || player == null) return false;
        access.honeydusk$due(false);
        var camera = game.gameRenderer.getMainCamera();
        float blockFactor = access.honeydusk$flicker() + 1.4f;
        var blockTint = ARGB.vector3fFromRGB24(BLOCK_LIGHT_TINT);
        // the sky's share of the light and its colour, as 1.21.1 reckons them from the darkening of the sky (the timeline of
        // later versions follows the same curve: full by day, 0.24 and #7a7aff at night); a lightning flash lights it fully
        float darken = level.getSkyDarken(1.0f);
        float skyFactor = level.getSkyFlashTime() > 0 ? 1.0f : darken * 0.95f + 0.05f;
        var skyLight = new org.joml.Vector3f(darken, darken, 1.0f).lerp(new org.joml.Vector3f(1.0f, 1.0f, 1.0f), 0.35f);
        var dimension = level.dimension();
        var ambient = ARGB.vector3fFromRGB24(dimension == Level.OVERWORLD ? OVERWORLD_AMBIENT : dimension == Level.NETHER ? NETHER_AMBIENT
                : dimension == Level.END ? END_AMBIENT : 0);
        float gamma = game.options.gamma().get().floatValue();
        float darknessOption = game.options.darknessEffectScale().get().floatValue();
        var darknessOn = player.getEffect(MobEffects.DARKNESS);
        float darknessEffect = (darknessOn == null || darknessOn.getFactorData().isEmpty() ? 0.0f : darknessOn.getFactorData().get().getFactor(player, partialTick)) * darknessOption;
        float brightness = Math.max(0.0f, gamma - darknessEffect);
        float darkness = access.honeydusk$darkness(player, darknessEffect, partialTick) * darknessOption;
        float water = player.getWaterVision();
        float nightVision = player.hasEffect(MobEffects.NIGHT_VISION) ? GameRenderer.getNightVisionScale(player, partialTick)
                : water > 0.0f && player.hasEffect(MobEffects.CONDUIT_POWER) ? water : 0.0f;
        var nightVisionColor = ARGB.vector3fFromRGB24(NIGHT_VISION_COLOR);
        float darkened = access.honeydusk$renderer().getDarkenWorldAmount(partialTick);
        // what Honeydusk does to the lightmap's state in 26.1
        if (HoneyduskOptions.catEyes()) brightness = CAT_EYES;
        if (Atmosphere.ready()) skyFactor = Atmosphere.lightmap(skyLight, skyFactor, ambient, blockTint);
        var device = honeydusk.gpu.Gpu.device();
        if (info == null) info = device.createBuffer(() -> "Honeydusk lightmap", GpuBuffer.USAGE_UNIFORM | GpuBuffer.USAGE_COPY_DST, SIZE);
        DATA.clear();
        Std140Builder.intoBuffer(DATA).putFloat(skyFactor).putFloat(blockFactor).putFloat(nightVision).putFloat(darkness).putFloat(darkened)
                .putFloat(brightness).putVec3(blockTint).putVec3(skyLight).putVec3(ambient).putVec3(nightVisionColor);
        DATA.position(0).limit(SIZE);
        var encoder = device.createCommandEncoder();
        encoder.writeToBuffer(info.slice(), DATA);
        var target = honeydusk.gpu.Gpu.wrapped(access.honeydusk$texture().getId(), "lightmap", honeydusk.gpu.TextureFormat.RGBA8, 16, 16);
        try (var pass = encoder.createRenderPass(() -> "Honeydusk lightmap", target, OptionalInt.empty())) {
            pass.setPipeline(PIPELINE);
            honeydusk.gpu.Gpu.bindDefaultUniforms(pass);
            pass.setUniform("LightmapInfo", info);
            pass.draw(0, 3);
        }
        return true;
    }
}
