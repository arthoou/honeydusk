package honeydusk.compat;

import com.mojang.blaze3d.buffers.GpuBuffer;
import com.mojang.blaze3d.buffers.Std140Builder;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.platform.DepthTestFunction;
import com.mojang.blaze3d.shaders.UniformType;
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
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.world.attribute.EnvironmentAttributes;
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

    private static final RenderPipeline PIPELINE = RenderPipeline.builder().withLocation(Identifier.fromNamespaceAndPath("honeydusk", "pipeline/lightmap"))
            .withVertexShader("core/screenquad").withFragmentShader(Identifier.fromNamespaceAndPath("honeydusk", "core/lightmap"))
            .withUniform("LightmapInfo", UniformType.UNIFORM_BUFFER).withVertexFormat(DefaultVertexFormat.EMPTY, VertexFormat.Mode.TRIANGLES)
            .withDepthWrite(false).withDepthTestFunction(DepthTestFunction.NO_DEPTH_TEST).build();
    private static final ByteBuffer DATA = ByteBuffer.allocateDirect(SIZE).order(ByteOrder.nativeOrder());
    private static GpuBuffer info;

    private Lightmap() {}

    // the text of its shader, which goes in with Honeydusk's own shaders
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
        float skyFactor = camera.attributeProbe().getValue(EnvironmentAttributes.SKY_LIGHT_FACTOR, partialTick);
        var skyLight = ARGB.vector3fFromRGB24(camera.attributeProbe().getValue(EnvironmentAttributes.SKY_LIGHT_COLOR, partialTick));
        var flash = level.endFlashState();
        if (flash != null && !game.options.hideLightningFlash().get()) {
            float intensity = flash.getIntensity(partialTick);
            skyFactor += game.gui.getBossOverlay().shouldCreateWorldFog() ? intensity / 3.0f : intensity;
        }
        var dimension = level.dimension();
        var ambient = ARGB.vector3fFromRGB24(dimension == Level.OVERWORLD ? OVERWORLD_AMBIENT : dimension == Level.NETHER ? NETHER_AMBIENT
                : dimension == Level.END ? END_AMBIENT : 0);
        float gamma = game.options.gamma().get().floatValue();
        float darknessOption = game.options.darknessEffectScale().get().floatValue();
        float darknessEffect = player.getEffectBlendFactor(MobEffects.DARKNESS, partialTick) * darknessOption;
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
        var device = RenderSystem.getDevice();
        if (info == null) info = device.createBuffer(() -> "Honeydusk lightmap", GpuBuffer.USAGE_UNIFORM | GpuBuffer.USAGE_COPY_DST, SIZE);
        DATA.clear();
        Std140Builder.intoBuffer(DATA).putFloat(skyFactor).putFloat(blockFactor).putFloat(nightVision).putFloat(darkness).putFloat(darkened)
                .putFloat(brightness).putVec3(blockTint).putVec3(skyLight).putVec3(ambient).putVec3(nightVisionColor);
        DATA.position(0).limit(SIZE);
        var encoder = device.createCommandEncoder();
        encoder.writeToBuffer(info.slice(), DATA);
        try (var pass = encoder.createRenderPass(() -> "Honeydusk lightmap", access.honeydusk$view(), OptionalInt.empty())) {
            pass.setPipeline(PIPELINE);
            RenderSystem.bindDefaultUniforms(pass);
            pass.setUniform("LightmapInfo", info);
            pass.draw(0, 3);
        }
        return true;
    }
}
