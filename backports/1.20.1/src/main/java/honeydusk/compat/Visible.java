package honeydusk.compat;

import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.chunk.ChunkRenderDispatcher.RenderChunk;

// 1.21.1's list of the sections in sight. 1.20.1 lists them wrapped, each with the step of the walk that found it; this
// keeps the sections themselves in the same order, made again each time the game's list is, and gives back the game's
// wrappers for any part of it.
public final class Visible {
    public static final ObjectArrayList<RenderChunk> SECTIONS = new ObjectArrayList<>();
    private static final IdentityHashMap<RenderChunk, LevelRenderer.RenderChunkInfo> INFOS = new IdentityHashMap<>();
    // wrappers for sections Honeydusk adds to the list, as the game makes them for the sections it starts its walk from
    private static final IdentityHashMap<RenderChunk, LevelRenderer.RenderChunkInfo> MADE = new IdentityHashMap<>();

    private Visible() {}

    public static void take(List<LevelRenderer.RenderChunkInfo> infos) {
        SECTIONS.clear();
        INFOS.clear();
        for (int at = 0, size = infos.size(); at < size; at++) {
            var info = infos.get(at);
            SECTIONS.add(info.chunk);
            INFOS.put(info.chunk, info);
        }
    }

    public static void clear() {
        SECTIONS.clear();
        INFOS.clear();
        MADE.clear();
    }

    // the game's wrappers for these sections, in their order, into a list of the caller's own
    public static ObjectArrayList<LevelRenderer.RenderChunkInfo> infos(List<RenderChunk> sections, ObjectArrayList<LevelRenderer.RenderChunkInfo> into) {
        into.clear();
        for (int at = 0, size = sections.size(); at < size; at++) {
            var section = sections.get(at);
            var info = INFOS.get(section);
            if (info == null) info = MADE.computeIfAbsent(section, made -> new LevelRenderer.RenderChunkInfo(made, null, 0));
            into.add(info);
        }
        return into;
    }
}
