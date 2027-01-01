package honeydusk.compat;

import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import java.util.LinkedHashSet;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.chunk.ChunkRenderDispatcher;

// The sections 1.20.1's walk from the camera reaches go into one set; this one also keeps them in a list, in the order they
// were reached, as 1.21.1 hands them over from its graph.
public final class ReachedSet extends LinkedHashSet<LevelRenderer.RenderChunkInfo> {
    public final ObjectArrayList<ChunkRenderDispatcher.RenderChunk> reached = honeydusk.render.SkySight.begin();

    public ReachedSet(int size) { super(size); }

    @Override
    public boolean add(LevelRenderer.RenderChunkInfo info) {
        if (!super.add(info)) return false;
        reached.add(info.chunk);
        return true;
    }
}
