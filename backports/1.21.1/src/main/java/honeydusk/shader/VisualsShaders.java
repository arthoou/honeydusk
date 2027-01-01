package honeydusk.shader;

import honeydusk.Honeydusk;
import honeydusk.budget.Meter;
import honeydusk.budget.WorldScale;
import honeydusk.gpu.Gpu;
import honeydusk.gpu.PostChain;
import honeydusk.gpu.ShaderSources;
import honeydusk.visuals.Decals;
import honeydusk.visuals.PhotoPass;
import honeydusk.visuals.PostShaders;
import java.io.IOException;
import net.minecraft.resources.ResourceLocation;

// Rebuild Honeydusk's own programs and post effects without reloading Minecraft's resource packs.
public final class VisualsShaders {
    private VisualsShaders() {}

    public static void reload() {
        ShaderSources.patches((name, text) -> CloudShader.source(name, AirShader.land(name, TerrainShader.source(name, BodyFog.source(name, Glint.source(name, text))))));
        ShaderSources.forget();
        Gpu.device().clearPipelineCache();
        PostChain.forgetAll();
        honeydusk.compat.CloudRenderer.reload(net.minecraft.client.Minecraft.getInstance().getResourceManager());
        try {
            // the game's particle shader, with what it includes already written out, is what the sprites are drawn from
            String particle = ShaderSources.shader(ResourceLocation.withDefaultNamespace("core/particle"), honeydusk.gpu.ShaderType.FRAGMENT);
            ShaderSources.register(ResourceLocation.fromNamespaceAndPath("honeydusk", "shaders/core/sprite.fsh"), Decals.spriteSource(particle));
            for (String shader : PostShaders.SHADERS) {
                ShaderSources.register(ResourceLocation.fromNamespaceAndPath("honeydusk", "shaders/post/" + shader + ".fsh"), PostShaders.source(shader, false));
            }
            for (String shader : AirShader.SKIES) {
                ShaderSources.register(ResourceLocation.fromNamespaceAndPath("honeydusk", "shaders/" + shader + ".fsh"), AirShader.sky(shader, true, false));
            }
            // the lightmap of 26.1 (honeydusk.compat.Lightmap)
            ShaderSources.register(ResourceLocation.fromNamespaceAndPath("honeydusk", "shaders/core/lightmap.fsh"), honeydusk.compat.Lightmap.source());
            ShaderSources.register(ResourceLocation.fromNamespaceAndPath("honeydusk", "shaders/" + AirShader.SKY + ".vsh"), AirShader.sky(AirShader.SKY, false, false));
            if (PostShaders.QUAD.startsWith("honeydusk:")) {
                ShaderSources.register(ResourceLocation.fromNamespaceAndPath("honeydusk", "shaders/post/quad.vsh"), PostShaders.quadSource());
            }
            PostChain.register(ResourceLocation.fromNamespaceAndPath("honeydusk", "post_effect/visuals.json"), PostShaders.chain(false));
            PostChain.register(ResourceLocation.fromNamespaceAndPath("honeydusk", "post_effect/visuals_fast.json"), PostShaders.chain(true));
            PostChain.register(ResourceLocation.fromNamespaceAndPath("honeydusk", "post_effect/photo.json"), PhotoPass.chain());
            PostChain.register(ResourceLocation.fromNamespaceAndPath("honeydusk", "post_effect/measure.json"), Meter.chain(false));
            PostChain.register(ResourceLocation.fromNamespaceAndPath("honeydusk", "post_effect/measure_fast.json"), Meter.chain(true));
            PostChain.register(ResourceLocation.fromNamespaceAndPath("honeydusk", "post_effect/gauge.json"), Meter.gaugeChain());
            PostChain.register(ResourceLocation.fromNamespaceAndPath("honeydusk", "post_effect/world_scale.json"), WorldScale.chain());
        } catch (IOException | RuntimeException failure) {
            Honeydusk.LOG.warn("Honeydusk's shaders could not be loaded: {}", failure.toString());
        }
    }
}
