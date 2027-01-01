package honeydusk.render;

import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import it.unimi.dsi.fastutil.objects.ObjectListIterator;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.chunk.ChunkRenderDispatcher.RenderChunk;

public final class SectionCulling {
    private static final ObjectArrayList<RenderChunk> SHOWN = new ObjectArrayList<>();

    private SectionCulling() {}

    public static ObjectListIterator<RenderChunk> shown(ObjectArrayList<RenderChunk> visible) {
        SHOWN.clear();
        var camera = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition();
        var hidden = GroundOcclusion.hidden(camera.x, camera.y, camera.z);
        var collector = GroundOcclusion.collector(camera.x, camera.y, camera.z);
        double covered = hidden == null ? 0.0 : GroundOcclusion.reach(visible, camera.x, camera.y, camera.z);
        long signature = 0;
        for (int section = 0; section < visible.size(); section++) {
            var renderSection = visible.get(section);
            var origin = renderSection.getOrigin();
            long place = origin.asLong();
            long bounds = renderSection.getCompiledChunk() instanceof SectionBounds.Access measured ? measured.honeydusk$bounds() : SectionBounds.WHOLE;
            signature += (place * 31 + 1) * (bounds + 7);
            int index = renderSection.index;
            if (collector != null) {
                collector.add(place);
                collector.add(bounds);
                collector.add(index);
            }
            if (hidden != null && index < hidden.length && hidden[index] == place && GroundOcclusion.apart(origin, camera.x, camera.y, camera.z) < covered) continue;
            if (FogReach.hides((float) (camera.x - origin.getX()), (float) (camera.y - origin.getY()), (float) (camera.z - origin.getZ()), bounds)) continue;
            SHOWN.add(renderSection);
        }
        GroundOcclusion.frame(signature);
        if (collector != null) GroundOcclusion.trace(collector, camera.x, camera.y, camera.z, signature);
        return SHOWN.listIterator(0);
    }

    // 1.21.1 walks the list once a layer, the translucent one from its far end: the shown sections are found with the first layer
    // the sections shown of this frame's list, worked out with its first layer
    public static ObjectArrayList<RenderChunk> shownList(ObjectArrayList<RenderChunk> visible, boolean first) {
        if (first) shown(visible);
        return SHOWN;
    }

    public static ObjectListIterator<RenderChunk> shown(ObjectArrayList<RenderChunk> visible, boolean first, int from) {
        if (first) shown(visible);
        return SHOWN.listIterator(from == 0 ? 0 : SHOWN.size());
    }
}