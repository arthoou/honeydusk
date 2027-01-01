package honeydusk.mixin;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.systems.RenderSystem;
import honeydusk.budget.Timing;
import honeydusk.budget.WorldScale;
import honeydusk.gpu.Gpu;
import honeydusk.gpu.PostChain;
import honeydusk.render.EarlyShaders;
import honeydusk.render.FarLand;
import honeydusk.visuals.Decals;
import honeydusk.visuals.PhotoPass;
import honeydusk.visuals.PostShaders;
import java.util.OptionalDouble;
import java.util.OptionalInt;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.LightTexture;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// once the world of a frame is drawn: Honeydusk's sprites, then its passes over the image
@Mixin(LevelRenderer.class)
abstract class WorldEffectsMixin {
    @Unique private static boolean honeydusk$early;

    @Inject(method = "renderLevel", at = @At("TAIL"))
    private void honeydusk$sprites(com.mojang.blaze3d.vertex.PoseStack pose, float partialTick, long nanos, boolean outline, Camera camera, GameRenderer renderer,
                                   LightTexture light, Matrix4f projection, CallbackInfo info) {
        var modelView = new Matrix4f(pose.last().pose());
        // the pipelines Honeydusk draws with are made once, before the first frame that may need them
        if (!honeydusk$early) {
            honeydusk$early = true;
            for (var own : EarlyShaders.own()) Gpu.device().precompilePipeline(own);
            for (var layer : honeydusk.compat.ChunkSectionLayer.values()) {
                Gpu.device().precompilePipeline(layer.pipeline());
                Gpu.device().precompilePipeline(FarLand.of(layer.pipeline()));
            }
        }
        Decals.prepare();
        var target = Minecraft.getInstance().getMainRenderTarget();
        if (Decals.ready()) {
            var transforms = RenderSystem.getModelViewStack();
            transforms.pushPose();
            try {
                transforms.mulPoseMatrix(modelView);
                Decals.place();
                try (var pass = Gpu.device().createCommandEncoder().createRenderPass(() -> "Honeydusk sprites", Gpu.color(target), OptionalInt.empty(), Gpu.depth(target),
                        OptionalDouble.empty())) {
                    Decals.render(pass);
                }
            } finally {
                transforms.popPose();
            }
        }
        Timing.gauge(null);
        honeydusk$visuals(target);
        PhotoPass.run(target, null);
        WorldScale.finish(null);
    }

    @Unique
    private static void honeydusk$visuals(RenderTarget target) {
        if (!PostShaders.wanted()) return;
        PostShaders.prepare();
        var chain = PostChain.get(PostShaders.effect());
        if (chain == null) return;
        PostShaders.feed(chain);
        Timing.process(chain, target, null);
    }
}
