package honeydusk.compat;

import com.mojang.blaze3d.vertex.MeshData;
import java.util.EnumMap;
import java.util.Map;
import net.minecraft.client.renderer.chunk.SectionCompiler;

// the meshes a section was compiled into, by the layer names of 1.21.5 and later (1.21.1 keys them by render type)
public final class Layers {
    private Layers() {}

    public static Map<ChunkSectionLayer, MeshData> of(SectionCompiler.Results results) {
        var layers = new EnumMap<ChunkSectionLayer, MeshData>(ChunkSectionLayer.class);
        for (var entry : results.renderedLayers.entrySet()) {
            var layer = ChunkSectionLayer.of(entry.getKey());
            if (layer != null) layers.put(layer, entry.getValue());
        }
        return layers;
    }
}
