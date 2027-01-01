package honeydusk.mixin;

import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.chunk.RenderRegionCache;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

// 1.21.1 makes a new cache of chunk copies every frame to build sections from; one is kept and emptied instead, which holds
// the same copies, those made this frame, and nothing from frames before
@Mixin(LevelRenderer.class)
abstract class RegionCacheReuseMixin {
    @Unique private static final boolean honeydusk$ON = !"false".equals(System.getProperty("honeydusk.regioncache"));
    @Unique private RenderRegionCache honeydusk$cache;

    @Redirect(require = 1, method = "compileSections", at = @At(value = "NEW", target = "net/minecraft/client/renderer/chunk/RenderRegionCache"))
    private RenderRegionCache honeydusk$cache() {
        if (!honeydusk$ON) return new RenderRegionCache();
        var cache = honeydusk$cache;
        if (cache == null) return honeydusk$cache = new RenderRegionCache();
        var chunks = ((RegionCacheAccess) cache).honeydusk$chunks();
        // a cache that grew over a burst of builds is let go, so emptying stays cheap
        if (chunks.size() > 64) return honeydusk$cache = new RenderRegionCache();
        if (!chunks.isEmpty()) chunks.clear();
        return cache;
    }
}
