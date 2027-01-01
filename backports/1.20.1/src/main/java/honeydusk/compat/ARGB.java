package honeydusk.compat;

import org.joml.Vector3f;
import org.joml.Vector4f;

// the colour helpers of 1.21.2 and later (net.minecraft.util.ARGB), for 1.21.1: a colour is 0xAARRGGBB
public final class ARGB {
    private ARGB() {}

    public static int alpha(int color) { return color >>> 24; }

    public static int red(int color) { return color >> 16 & 255; }

    public static int green(int color) { return color >> 8 & 255; }

    public static int blue(int color) { return color & 255; }

    public static float alphaFloat(int color) { return alpha(color) / 255.0f; }

    public static float redFloat(int color) { return red(color) / 255.0f; }

    public static float greenFloat(int color) { return green(color) / 255.0f; }

    public static float blueFloat(int color) { return blue(color) / 255.0f; }

    public static int color(int alpha, int red, int green, int blue) { return (alpha & 255) << 24 | (red & 255) << 16 | (green & 255) << 8 | blue & 255; }

    public static int color(int red, int green, int blue) { return color(255, red, green, blue); }

    private static int unit(float value) { return Math.round(net.minecraft.util.Mth.clamp(value, 0.0f, 1.0f) * 255.0f); }

    public static int colorFromFloat(float alpha, float red, float green, float blue) { return color(unit(alpha), unit(red), unit(green), unit(blue)); }

    public static int multiply(int first, int second) {
        return color(alpha(first) * alpha(second) / 255, red(first) * red(second) / 255, green(first) * green(second) / 255, blue(first) * blue(second) / 255);
    }

    public static Vector3f vector3fFromRGB24(int color) { return new Vector3f(redFloat(color), greenFloat(color), blueFloat(color)); }

    public static Vector4f vector4fFromARGB32(int color) { return new Vector4f(redFloat(color), greenFloat(color), blueFloat(color), alphaFloat(color)); }

    // 1.21.1 keeps a picture's pixels as 0xAABBGGRR
    public static int fromABGR(int abgr) { return abgr & 0xFF00FF00 | (abgr & 0xFF) << 16 | abgr >> 16 & 0xFF; }

    public static int toABGR(int argb) { return fromABGR(argb); }
}
