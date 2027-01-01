package honeydusk.compat;

import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.blaze3d.vertex.VertexFormatElement;
import org.joml.Matrix4f;
import org.joml.Vector3f;

// 1.21's way of adding a vertex, where its parts come in any order and the next vertex ends the last, over 1.20.1's
// BufferBuilder, which takes the parts in the order of the vertex format and wants each vertex ended.
public final class Builder {
    private final BufferBuilder into;
    private final VertexFormatElement[] elements;
    private boolean open;
    private float x, y, z, u, v, normalX, normalY, normalZ;
    private int red = 255, green = 255, blue = 255, alpha = 255, overlayU, overlayV, lightU, lightV;

    public Builder(ByteBufferBuilder bytes, VertexFormat.Mode mode, VertexFormat format) { this(bytes.builder, mode, format); }

    // as 1.21's Tesselator.begin: the game's shared builder, drawn right away
    public static Builder tesselator(VertexFormat.Mode mode, VertexFormat format) {
        return new Builder(com.mojang.blaze3d.vertex.Tesselator.getInstance().getBuilder(), mode, format);
    }

    public Builder(BufferBuilder into, VertexFormat.Mode mode, VertexFormat format) {
        this.into = into;
        if (into.building()) {
            ((honeydusk.mixin.BufferBuilderAccess) into).honeydusk$reset();
            into.discard();
        }
        into.begin(mode, format);
        elements = format.getElements().toArray(VertexFormatElement[]::new);
    }

    private void flush() {
        if (!open) return;
        open = false;
        for (var element : elements) {
            switch (element.getUsage()) {
                case POSITION -> into.vertex(x, y, z);
                case COLOR -> into.color(red, green, blue, alpha);
                case NORMAL -> into.normal(normalX, normalY, normalZ);
                case UV -> {
                    if (element.getIndex() == 0) into.uv(u, v);
                    else if (element.getIndex() == 1) into.overlayCoords(overlayU, overlayV);
                    else into.uv2(lightU, lightV);
                }
                default -> {}
            }
        }
        into.endVertex();
    }

    public Builder addVertex(float x, float y, float z) {
        flush();
        open = true;
        this.x = x;
        this.y = y;
        this.z = z;
        return this;
    }

    public Builder addVertex(Vector3f place) { return addVertex(place.x(), place.y(), place.z()); }

    public Builder addVertex(Matrix4f pose, float x, float y, float z) {
        var place = pose.transformPosition(x, y, z, new Vector3f());
        return addVertex(place.x(), place.y(), place.z());
    }

    public Builder addVertex(PoseStack.Pose pose, float x, float y, float z) { return addVertex(pose.pose(), x, y, z); }

    public Builder setColor(int red, int green, int blue, int alpha) {
        this.red = red;
        this.green = green;
        this.blue = blue;
        this.alpha = alpha;
        return this;
    }

    public Builder setColor(float red, float green, float blue, float alpha) {
        return setColor((int) (red * 255.0f), (int) (green * 255.0f), (int) (blue * 255.0f), (int) (alpha * 255.0f));
    }

    public Builder setColor(int argb) { return setColor(argb >> 16 & 255, argb >> 8 & 255, argb & 255, argb >>> 24); }

    public Builder setUv(float u, float v) {
        this.u = u;
        this.v = v;
        return this;
    }

    public Builder setUv1(int u, int v) {
        overlayU = u;
        overlayV = v;
        return this;
    }

    public Builder setOverlay(int packed) { return setUv1(packed & 0xFFFF, packed >> 16 & 0xFFFF); }

    public Builder setUv2(int u, int v) {
        lightU = u;
        lightV = v;
        return this;
    }

    public Builder setLight(int packed) { return setUv2(packed & 0xFFFF, packed >> 16 & 0xFFFF); }

    public Builder setNormal(float x, float y, float z) {
        normalX = x;
        normalY = y;
        normalZ = z;
        return this;
    }

    public Mesh build() {
        flush();
        var made = into.endOrDiscardIfEmpty();
        return made == null ? null : new Mesh(made);
    }

    public Mesh buildOrThrow() {
        flush();
        return new Mesh(into.end());
    }
}
