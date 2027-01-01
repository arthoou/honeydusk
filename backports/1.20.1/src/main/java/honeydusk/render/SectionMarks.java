package honeydusk.render;

import net.minecraft.client.renderer.chunk.RenderChunkRegion;
import net.minecraft.client.renderer.chunk.ChunkRenderDispatcher;
import net.minecraft.core.SectionPos;
import honeydusk.shader.PlantSway;
import honeydusk.shader.WindMarks;

// what is marked in a section once it is compiled, from either form of compile
public final class SectionMarks {
    private SectionMarks() {}

    public static void finish(SectionPos section, RenderChunkRegion region, ChunkRenderDispatcher.RenderChunk.RebuildTask.CompileResults results) {
        PlantSway.mark(section, region, results);
        WindMarks.mark(section, region, results);
        FarLeaves.mark(section, region, results);
        TranslucentFaces.mark(section, results);
    }
}
