package honeydusk.compat;

import com.mojang.blaze3d.platform.NativeImage;

// pixels as 0xAARRGGBB, the way 1.21.2 and later read and write them; 1.21.1 keeps them as 0xAABBGGRR
public final class Pixels {
    private Pixels() {}

    public static int get(NativeImage image, int x, int y) { return ARGB.fromABGR(image.getPixelRGBA(x, y)); }

    public static void set(NativeImage image, int x, int y, int argb) { image.setPixelRGBA(x, y, ARGB.toABGR(argb)); }

    // every pixel, row by row, as 0xAARRGGBB
    public static int[] all(NativeImage image) {
        int[] pixels = image.getPixelsRGBA();
        for (int at = 0; at < pixels.length; at++) pixels[at] = ARGB.fromABGR(pixels[at]);
        return pixels;
    }
}
