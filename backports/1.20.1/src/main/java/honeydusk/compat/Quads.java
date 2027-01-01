package honeydusk.compat;

import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.core.Direction;
import org.joml.Vector3f;

// What a baked quad of 1.21.9 and later answers, read from the quad of 1.21.1: eight ints to a corner (x, y, z, colour, u,
// v, light, normal), with the light a model gives itself (an emissive face) in the seventh.
public final class Quads {
    private static final int STRIDE = 8;

    private Quads() {}

    public static Direction direction(BakedQuad quad) { return quad.getDirection(); }

    // the unit normal of each side, made once: 1.21.1 makes a new one every time it is asked
    private static final Vector3f[] UNITS = new Vector3f[6];

    static {
        for (var side : Direction.values()) UNITS[side.ordinal()] = side.step();
    }

    // never changed by whoever is handed it
    public static Vector3f unit(BakedQuad quad) { return UNITS[quad.getDirection().ordinal()]; }

    public static Vector3f position(BakedQuad quad, int corner) {
        int[] data = quad.getVertices();
        int at = corner * STRIDE;
        return new Vector3f(Float.intBitsToFloat(data[at]), Float.intBitsToFloat(data[at + 1]), Float.intBitsToFloat(data[at + 2]));
    }

    // u in the high half, v in the low half, as UVPair packs them
    public static long packedUV(BakedQuad quad, int corner) {
        int[] data = quad.getVertices();
        int at = corner * STRIDE;
        return (long) data[at + 4] << 32 | data[at + 5] & 0xFFFFFFFFL;
    }

    public static float unpackU(long packed) { return Float.intBitsToFloat((int) (packed >>> 32)); }

    public static float unpackV(long packed) { return Float.intBitsToFloat((int) packed); }

    // the block light the quad gives itself, the brightest of its corners
    public static int emission(BakedQuad quad) {
        int[] data = quad.getVertices();
        int most = 0;
        for (int corner = 0; corner < 4; corner++) most = Math.max(most, (data[corner * STRIDE + 6] & 0xFFFF) >> 4);
        return most;
    }
}
