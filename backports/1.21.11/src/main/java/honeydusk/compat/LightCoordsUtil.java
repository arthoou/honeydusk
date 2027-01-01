package honeydusk.compat;

import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockAndTintGetter;

// the packed light of a place, as the game names it from 26.1 on
public final class LightCoordsUtil {
    public static final int FULL_BRIGHT = LightTexture.FULL_BRIGHT, FULL_SKY = LightTexture.FULL_SKY;

    private LightCoordsUtil() {}

    public static int pack(int block, int sky) { return LightTexture.pack(block, sky); }

    public static int block(int coords) { return LightTexture.block(coords); }

    public static int sky(int coords) { return LightTexture.sky(coords); }

    public static int withBlock(int coords, int block) { return LightTexture.pack(block, LightTexture.sky(coords)); }

    public static int getLightCoords(BlockAndTintGetter level, BlockPos pos) { return LevelRenderer.getLightColor(level, pos); }
}
