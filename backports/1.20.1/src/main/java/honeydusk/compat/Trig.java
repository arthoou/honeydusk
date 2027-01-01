package honeydusk.compat;

// The table sine of 1.21.2 and later, read with a double. 1.21.1 reads the same table with a float, which drifts once the
// time in ticks grows large, so the slow swells of rain would not move as they do in later versions.
public final class Trig {
    private static final float[] SIN = new float[65536];

    static {
        for (int at = 0; at < SIN.length; at++) SIN[at] = (float) Math.sin(at * Math.PI * 2.0 / 65536.0);
    }

    private Trig() {}

    public static float sin(double value) { return SIN[(int) ((long) (value * 10430.378350470453) & 65535L)]; }

    public static float cos(double value) { return SIN[(int) ((long) (value * 10430.378350470453 + 16384.0) & 65535L)]; }
}
