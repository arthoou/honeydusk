package honeydusk.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import honeydusk.render.EntityPace;
import it.unimi.dsi.fastutil.longs.Long2ObjectMap;
import java.util.SortedSet;
import net.minecraft.client.Camera;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderBuffers;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderDispatcher;
import net.minecraft.server.level.BlockDestructionProgress;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// where 1.21.1 draws the creatures and things of a frame, for honeydusk.render.EntityPace
@Mixin(LevelRenderer.class)
abstract class EntityPaceLevelMixin {
    @Shadow @Final private RenderBuffers renderBuffers;
    @Shadow @Final private Long2ObjectMap<SortedSet<BlockDestructionProgress>> destructionProgress;
    @Shadow @Final private BlockEntityRenderDispatcher blockEntityRenderDispatcher;

    @Shadow
    private void renderEntity(Entity entity, double x, double y, double z, float partialTick, PoseStack poseStack, MultiBufferSource buffers) {
        throw new AssertionError();
    }

    @Inject(require = 1, method = "renderLevel", at = @At(value = "INVOKE_STRING", target = "Lnet/minecraft/util/profiling/ProfilerFiller;popPush(Ljava/lang/String;)V",
            args = "ldc=entities"))
    private void honeydusk$begin(PoseStack pose, float partialTick, long nanos, boolean outline, Camera camera, net.minecraft.client.renderer.GameRenderer renderer,
                                 net.minecraft.client.renderer.LightTexture light, org.joml.Matrix4f projection, CallbackInfo info) {
        var at = camera.getPosition();
        EntityPace.begin(at.x, at.y, at.z, pose.last().pose(), pose.last().normal());
    }

    @Redirect(require = 1, method = "renderLevel", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/LevelRenderer;renderEntity(Lnet/minecraft/world/entity/Entity;DDDFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;)V"))
    private void honeydusk$take(LevelRenderer self, Entity entity, double x, double y, double z, float partialTick, PoseStack poseStack, MultiBufferSource buffers) {
        var taking = EntityPace.take(entity, buffers);
        try {
            renderEntity(entity, x, y, z, partialTick, poseStack, taking);
        } finally {
            if (taking != buffers) EntityPace.taken();
        }
    }

    @Redirect(require = 2, method = "renderLevel", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/blockentity/BlockEntityRenderDispatcher;render(Lnet/minecraft/world/level/block/entity/BlockEntity;FLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;)V"))
    private <E extends BlockEntity> void honeydusk$takeBlock(BlockEntityRenderDispatcher dispatcher, E block, float partialTick, PoseStack poseStack, MultiBufferSource buffers) {
        var progress = destructionProgress.get(block.getBlockPos().asLong());
        boolean breaking = progress != null && !progress.isEmpty();
        var renderer = dispatcher.getRenderer(block);
        boolean near = renderer != null && renderer.shouldRender(block, dispatcher.camera.getPosition());
        if (EntityPace.keeps(block, breaking, near)) return;
        var taking = EntityPace.take(block, breaking, buffers);
        try {
            dispatcher.render(block, partialTick, poseStack, taking);
        } finally {
            if (taking != buffers) EntityPace.taken();
        }
    }

    // the creatures and things whose poses are kept go out with the rest, before the game closes the batch of solid blocks
    @Inject(require = 1, method = "renderLevel", at = @At(value = "INVOKE", ordinal = 0,
            target = "Lnet/minecraft/client/renderer/MultiBufferSource$BufferSource;endBatch(Lnet/minecraft/client/renderer/RenderType;)V", shift = At.Shift.BEFORE),
            slice = @org.spongepowered.asm.mixin.injection.Slice(from = @At(value = "INVOKE_STRING", target = "Lnet/minecraft/util/profiling/ProfilerFiller;popPush(Ljava/lang/String;)V",
                    args = "ldc=blockentities")))
    private void honeydusk$again(CallbackInfo info) {
        EntityPace.again(renderBuffers.bufferSource());
    }

    @Unique
    private static RenderType honeydusk$unused() { return null; }
}
