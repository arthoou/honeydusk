package honeydusk.compat;

import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.texture.OverlayTexture;
import honeydusk.compat.ARGB;

// the colour and light of each corner of a face, as the game of 26.1 hands them to a buffer
public class QuadInstance {
    private final int[] color = {-1, -1, -1, -1};
    private final int[] light = {LightTexture.FULL_BRIGHT, LightTexture.FULL_BRIGHT, LightTexture.FULL_BRIGHT, LightTexture.FULL_BRIGHT};
    private int overlay = OverlayTexture.NO_OVERLAY;

    public int getColor(int vertex) { return color[vertex]; }

    public void setColor(int vertex, int value) { color[vertex] = value; }

    public void setColor(int value) { java.util.Arrays.fill(color, value); }

    public void multiplyColor(int value) {
        for (int vertex = 0; vertex < 4; vertex++) color[vertex] = ARGB.multiply(color[vertex], value);
    }

    public int getLightCoords(int vertex) { return light[vertex]; }

    public void setLightCoords(int vertex, int value) { light[vertex] = value; }

    public void setLightCoords(int value) { java.util.Arrays.fill(light, value); }

    public int getLightCoordsWithEmission(int vertex, int emission) { return honeydusk.compat.Lightmap.withEmission(light[vertex], emission); }

    public int overlayCoords() { return overlay; }

    public void setOverlayCoords(int value) { overlay = value; }

    // what 1.21.11 hands to putBulkData: a brightness for each corner, one colour and a light for each corner
    public QuadInstance from(float[] brightness, float red, float green, float blue, float alpha, int[] lights, int overlayCoords) {
        for (int vertex = 0; vertex < 4; vertex++) {
            float shade = brightness[vertex];
            color[vertex] = ARGB.colorFromFloat(alpha, shade * red, shade * green, shade * blue);
            light[vertex] = lights[vertex];
        }
        overlay = overlayCoords;
        return this;
    }
}
