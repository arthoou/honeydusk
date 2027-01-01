package honeydusk.gpu;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import org.joml.Matrix4fc;
import org.joml.Vector2fc;
import org.joml.Vector2ic;
import org.joml.Vector3fc;
import org.joml.Vector3ic;
import org.joml.Vector4fc;
import org.joml.Vector4ic;
import org.lwjgl.system.MemoryStack;

// writes values with the std140 layout rules: scalars on 4 bytes, vec2 on 8, vec3, vec4 and matrix columns on 16
public final class Std140Builder {
    private final ByteBuffer contents;
    private final int start;

    private Std140Builder(ByteBuffer contents) {
        this.contents = contents.order(ByteOrder.nativeOrder());
        start = contents.position();
    }

    public static Std140Builder intoBuffer(ByteBuffer buffer) { return new Std140Builder(buffer); }

    public static Std140Builder onStack(MemoryStack stack, int size) { return new Std140Builder(stack.calloc(size)); }

    // what was written, from its start
    public ByteBuffer get() {
        return contents.duplicate().order(ByteOrder.nativeOrder()).limit(contents.position()).position(start);
    }

    // steps over the padding without writing it: what was put there before stays (Honeydusk fills some padding itself)
    public Std140Builder align(int alignment) {
        int at = contents.position() - start;
        int padded = (at + alignment - 1) / alignment * alignment;
        contents.position(start + padded);
        return this;
    }

    public Std140Builder putFloat(float value) { align(4); contents.putFloat(value); return this; }

    public Std140Builder putInt(int value) { align(4); contents.putInt(value); return this; }

    public Std140Builder putVec2(float x, float y) { align(8); contents.putFloat(x).putFloat(y); return this; }

    public Std140Builder putVec2(Vector2fc value) { return putVec2(value.x(), value.y()); }

    public Std140Builder putIVec2(int x, int y) { align(8); contents.putInt(x).putInt(y); return this; }

    public Std140Builder putIVec2(Vector2ic value) { return putIVec2(value.x(), value.y()); }

    public Std140Builder putVec3(float x, float y, float z) { align(16); contents.putFloat(x).putFloat(y).putFloat(z); return this; }

    public Std140Builder putVec3(Vector3fc value) { return putVec3(value.x(), value.y(), value.z()); }

    public Std140Builder putIVec3(int x, int y, int z) { align(16); contents.putInt(x).putInt(y).putInt(z); return this; }

    public Std140Builder putIVec3(Vector3ic value) { return putIVec3(value.x(), value.y(), value.z()); }

    public Std140Builder putVec4(float x, float y, float z, float w) { align(16); contents.putFloat(x).putFloat(y).putFloat(z).putFloat(w); return this; }

    public Std140Builder putVec4(Vector4fc value) { return putVec4(value.x(), value.y(), value.z(), value.w()); }

    public Std140Builder putIVec4(int x, int y, int z, int w) { align(16); contents.putInt(x).putInt(y).putInt(z).putInt(w); return this; }

    public Std140Builder putIVec4(Vector4ic value) { return putIVec4(value.x(), value.y(), value.z(), value.w()); }

    public Std140Builder putMat4f(Matrix4fc matrix) {
        align(16);
        matrix.get(contents.position(), contents);
        contents.position(contents.position() + 64);
        return this;
    }
}
