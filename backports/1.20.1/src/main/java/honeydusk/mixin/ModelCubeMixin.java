package honeydusk.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.model.geom.ModelPart;
import org.joml.Vector3f;
import org.lwjgl.system.MemoryUtil;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import honeydusk.HoneyduskOptions;
import honeydusk.render.CubeVertices;

@Mixin(ModelPart.Cube.class)
abstract class ModelCubeMixin {
    @Shadow @Final private ModelPart.Polygon[] polygons;
    @Unique private final Vector3f honeydusk$normal = new Vector3f();

    @Inject(require = 1, method = "compile", at = @At("HEAD"), cancellable = true)
    private void honeydusk$compile(PoseStack.Pose pose, VertexConsumer builder, int light, int overlay, float red, float green, float blue, float alpha, CallbackInfo info) {
        if (!(builder instanceof CubeVertices fast) || !HoneyduskOptions.terrainBatching()) return;
        long at = fast.honeydusk$reserve(polygons.length * 4);
        if (at == 0L) return;
        var matrix = pose.pose();
        float m00 = matrix.m00(), m01 = matrix.m01(), m02 = matrix.m02();
        float m10 = matrix.m10(), m11 = matrix.m11(), m12 = matrix.m12();
        float m20 = matrix.m20(), m21 = matrix.m21(), m22 = matrix.m22();
        float m30 = matrix.m30(), m31 = matrix.m31(), m32 = matrix.m32();
        // the colour as 1.20.1's buffer keeps it, each part cut to a byte the way it cuts them: red first
        int tint = honeydusk$byte(red) | honeydusk$byte(green) << 8 | honeydusk$byte(blue) << 16 | honeydusk$byte(alpha) << 24;
        for (var polygon : polygons) {
            var normal = honeydusk.compat.Poses.transformNormal(pose, polygon.normal, honeydusk$normal);
            int packed = honeydusk$part(normal.x()) | honeydusk$part(normal.y()) << 8 | honeydusk$part(normal.z()) << 16;
            for (var vertex : polygon.vertices) {
                // 1.21.1 keeps a corner in sixteenths of a block
                float x = vertex.pos.x() / 16.0f, y = vertex.pos.y() / 16.0f, z = vertex.pos.z() / 16.0f;
                MemoryUtil.memPutFloat(at, m00 * x + (m10 * y + (m20 * z + m30)));
                MemoryUtil.memPutFloat(at + 4L, m01 * x + (m11 * y + (m21 * z + m31)));
                MemoryUtil.memPutFloat(at + 8L, m02 * x + (m12 * y + (m22 * z + m32)));
                MemoryUtil.memPutInt(at + 12L, tint);
                MemoryUtil.memPutFloat(at + 16L, vertex.u);
                MemoryUtil.memPutFloat(at + 20L, vertex.v);
                MemoryUtil.memPutInt(at + 24L, overlay);
                MemoryUtil.memPutInt(at + 28L, light);
                MemoryUtil.memPutInt(at + 32L, packed);
                at += CubeVertices.VERTEX_BYTES;
            }
        }
        info.cancel();
    }

    @Unique
    private static int honeydusk$byte(float value) { return (int) (value * 255.0f) & 0xFF; }

    @Unique
    private static int honeydusk$part(float value) {
        return (int) (Math.max(-1.0f, Math.min(1.0f, value)) * 127.0f) & 0xFF;
    }
}