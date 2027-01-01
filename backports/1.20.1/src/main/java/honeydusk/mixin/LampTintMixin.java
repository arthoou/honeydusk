package honeydusk.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import honeydusk.compat.QuadInstance;
import honeydusk.compat.QuadSink;
import honeydusk.light.CornerShade;
import honeydusk.light.LampTints;
import net.minecraft.client.renderer.block.ModelBlockRenderer;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

// In 1.21.11 a face of a block goes to its buffer with one tint and a brightness for each corner. Honeydusk shades and tints
// corner by corner, as the game of 26.1 lets it: the corners are deepened before the tint, the lamps colour them after it.
@Mixin(ModelBlockRenderer.class)
abstract class LampTintMixin {
    @Unique private static final ThreadLocal<QuadInstance> honeydusk$FACE = ThreadLocal.withInitial(QuadInstance::new);

    @Unique
    private static boolean honeydusk$coloured(BakedQuad quad) {
        int[] data = quad.getVertices();
        for (int corner = 0; corner < 4; corner++) if (data[corner * 8 + 3] != -1) return true;
        return false;
    }

    @Redirect(require = 1, method = "putQuadData", at = @At(value = "INVOKE",
            target = "Lcom/mojang/blaze3d/vertex/VertexConsumer;putBulkData(Lcom/mojang/blaze3d/vertex/PoseStack$Pose;Lnet/minecraft/client/renderer/block/model/BakedQuad;[FFFF[IIZ)V"))
    private void honeydusk$corners(VertexConsumer consumer, PoseStack.Pose pose, BakedQuad quad, float[] brightness, float red, float green, float blue,
                                   int[] lights, int overlay, boolean ownColours, BlockAndTintGetter level, BlockState state, BlockPos pos) {
        // a model that colours its own corners is drawn the game's way, which reads those colours
        if (ownColours && honeydusk$coloured(quad)) {
            consumer.putBulkData(pose, quad, brightness, red, green, blue, lights, overlay, true);
            return;
        }
        // 1.20.1 draws a block face fully opaque
        var face = honeydusk$FACE.get().from(brightness, 1.0f, 1.0f, 1.0f, 1.0f, lights, overlay);
        if (CornerShade.on()) CornerShade.deepen(face);
        if (red != 1.0f || green != 1.0f || blue != 1.0f) face.multiplyColor(honeydusk.compat.ARGB.colorFromFloat(1.0f, red, green, blue));
        LampTints.tint(pos, quad, face);
        QuadSink.put(consumer, pose, quad, face);
    }
}
