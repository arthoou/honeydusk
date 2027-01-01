package honeydusk.compat.state;

// what the sky of the frame is made of, as 1.21.9 and later keep it: angles in radians, colours as 0xAARRGGBB
public class SkyRenderState {
    public enum Skybox { NONE, OVERWORLD, END }

    public enum MoonPhase {
        FULL_MOON, WANING_GIBBOUS, THIRD_QUARTER, WANING_CRESCENT, NEW_MOON, WAXING_CRESCENT, FIRST_QUARTER, WAXING_GIBBOUS;

        public int index() { return ordinal(); }
    }

    public Skybox skybox = Skybox.NONE;
    public boolean shouldRenderDarkDisc;
    public float sunAngle, moonAngle, starAngle;
    public float rainBrightness, starBrightness;
    public int sunriseAndSunsetColor;
    public MoonPhase moonPhase = MoonPhase.FULL_MOON;
    public int skyColor;
    public float endFlashIntensity, endFlashXAngle, endFlashYAngle;
}
