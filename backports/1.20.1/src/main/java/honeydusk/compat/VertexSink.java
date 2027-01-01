package honeydusk.compat;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import org.joml.Matrix4f;
import org.joml.Vector3f;

// A buffer written the way 1.21 writes vertices (addVertex, then its parts in any order, the next vertex ending the last),
// that the game of 1.20.1 fills through its own VertexConsumer: each part it sends is passed on, endVertex has nothing left
// to do, and a whole vertex goes in at once.
public interface VertexSink extends VertexConsumer {
    VertexConsumer addVertex(float x, float y, float z);

    VertexConsumer setColor(int red, int green, int blue, int alpha);

    VertexConsumer setUv(float u, float v);

    VertexConsumer setUv1(int u, int v);

    VertexConsumer setUv2(int u, int v);

    VertexConsumer setNormal(float x, float y, float z);

    default void addVertex(float x, float y, float z, int color, float u, float v, int overlay, int light, float normalX, float normalY, float normalZ) {
        addVertex(x, y, z);
        setColor(color);
        setUv(u, v);
        setOverlay(overlay);
        setLight(light);
        setNormal(normalX, normalY, normalZ);
    }

    default VertexConsumer setColor(float red, float green, float blue, float alpha) {
        return setColor((int) (red * 255.0f), (int) (green * 255.0f), (int) (blue * 255.0f), (int) (alpha * 255.0f));
    }

    default VertexConsumer setColor(int argb) { return setColor(argb >> 16 & 255, argb >> 8 & 255, argb & 255, argb >>> 24); }

    default VertexConsumer setLight(int packed) { return setUv2(packed & 0xFFFF, packed >> 16 & 0xFFFF); }

    default VertexConsumer setOverlay(int packed) { return setUv1(packed & 0xFFFF, packed >> 16 & 0xFFFF); }

    default VertexConsumer addVertex(Vector3f place) { return addVertex(place.x(), place.y(), place.z()); }

    default VertexConsumer addVertex(Matrix4f pose, float x, float y, float z) {
        var place = pose.transformPosition(x, y, z, new Vector3f());
        return addVertex(place.x(), place.y(), place.z());
    }

    default VertexConsumer addVertex(PoseStack.Pose pose, float x, float y, float z) { return addVertex(pose.pose(), x, y, z); }

    default VertexConsumer setNormal(PoseStack.Pose pose, float x, float y, float z) {
        var normal = Poses.transformNormal(pose, x, y, z, new Vector3f());
        return setNormal(normal.x(), normal.y(), normal.z());
    }

    // what the game of 1.20.1 sends
    @Override default VertexConsumer vertex(double x, double y, double z) { return addVertex((float) x, (float) y, (float) z); }

    @Override default VertexConsumer color(int red, int green, int blue, int alpha) { return setColor(red, green, blue, alpha); }

    @Override default VertexConsumer uv(float u, float v) { return setUv(u, v); }

    @Override default VertexConsumer overlayCoords(int u, int v) { return setUv1(u, v); }

    @Override default VertexConsumer uv2(int u, int v) { return setUv2(u, v); }

    @Override default VertexConsumer normal(float x, float y, float z) { return setNormal(x, y, z); }

    @Override default void endVertex() {}

    @Override
    default void vertex(float x, float y, float z, float red, float green, float blue, float alpha, float u, float v, int overlay, int light, float normalX, float normalY,
                        float normalZ) {
        addVertex(x, y, z, packed(red, green, blue, alpha), u, v, overlay, light, normalX, normalY, normalZ);
    }

    // 1.21 has no colour that stands for every vertex; nothing of the game's sets one on these buffers
    @Override default void defaultColor(int red, int green, int blue, int alpha) {}

    @Override default void unsetDefaultColor() {}

    static int packed(float red, float green, float blue, float alpha) {
        return (int) (alpha * 255.0f) << 24 | ((int) (red * 255.0f) & 255) << 16 | ((int) (green * 255.0f) & 255) << 8 | (int) (blue * 255.0f) & 255;
    }

    // a whole vertex into any buffer: at once into one of these, else as 1.20.1 writes one
    static void add(VertexConsumer into, float x, float y, float z, int color, float u, float v, int overlay, int light, float normalX, float normalY, float normalZ) {
        if (into instanceof VertexSink sink) {
            sink.addVertex(x, y, z, color, u, v, overlay, light, normalX, normalY, normalZ);
            return;
        }
        into.vertex(x, y, z, (color >> 16 & 255) / 255.0f, (color >> 8 & 255) / 255.0f, (color & 255) / 255.0f, (color >>> 24) / 255.0f, u, v, overlay, light, normalX, normalY, normalZ);
    }
}
