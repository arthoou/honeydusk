package honeydusk.compat;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.vertex.VertexFormat;
import honeydusk.gpu.FilterMode;
import honeydusk.gpu.Gpu;
import honeydusk.gpu.GpuBufferSlice;
import honeydusk.gpu.GpuTextureView;
import honeydusk.gpu.RenderPass;
import honeydusk.render.FarLand;
import honeydusk.render.SectionRuns;
import honeydusk.render.SunMap;
import java.util.EnumMap;
import java.util.List;
import java.util.OptionalDouble;
import java.util.OptionalInt;
import net.minecraft.client.Minecraft;

// what Honeydusk draws of the land in a frame, in the shape the game hands it from 1.21.5 on
public record ChunkSectionsToRender(GpuTextureView textureView, EnumMap<ChunkSectionLayer, List<RenderPass.Draw<GpuBufferSlice[]>>> drawsPerLayer,
                                    int maxIndicesRequired, GpuBufferSlice[] chunkSectionInfos) {
    private static final List<String> SECTION = List.of("ChunkSection");

    // where a layer is drawn to, as the game's render types of 1.21.1 send it
    private static RenderTarget output(ChunkSectionLayer layer) {
        var game = Minecraft.getInstance();
        RenderTarget target = switch (layer) {
            case TRANSLUCENT -> game.levelRenderer.getTranslucentTarget();
            case TRIPWIRE -> game.levelRenderer.getWeatherTarget();
            default -> null;
        };
        return target != null ? target : game.getMainRenderTarget();
    }

    // the game's cutout layer reads the atlas without its smaller pictures, the others with them
    private static boolean mipped(ChunkSectionLayer layer) { return layer != ChunkSectionLayer.CUTOUT; }

    // a layer, as the game's renderGroup of 1.21.5 and later draws each layer of a group
    public void renderLayer(ChunkSectionLayer layer) {
        var draws = drawsPerLayer.get(layer);
        if (draws == null || draws.isEmpty()) return;
        var sequential = Gpu.sequential(VertexFormat.Mode.QUADS);
        var index = maxIndicesRequired == 0 ? null : sequential.getBuffer(maxIndicesRequired);
        var type = maxIndicesRequired == 0 ? null : sequential.type();
        var target = output(layer);
        var game = Minecraft.getInstance();
        try (var pass = Gpu.device().createCommandEncoder().createRenderPass(() -> "Section layers for " + layer.label(), Gpu.color(target), OptionalInt.empty(),
                Gpu.depth(target), OptionalDouble.empty())) {
            pass.setPipeline(FarLand.chosen(layer.pipeline()));
            SunMap.bind(pass);
            Gpu.bindDefaultUniforms(pass);
            pass.bindTexture("Sampler2", honeydusk.compat.Lightmap.view(), Gpu.samplers().getClampToEdge(FilterMode.LINEAR));
            if (layer == ChunkSectionLayer.TRANSLUCENT) draws = draws instanceof SectionRuns runs ? runs.reversed() : com.google.common.collect.Lists.reverse(draws);
            pass.bindTexture("Sampler0", textureView, Gpu.samplers().getClampToEdge(FilterMode.NEAREST, mipped(layer)));
            if (draws instanceof SectionRuns runs) {
                for (var part : runs.parts()) {
                    FarLand.turn(pass, part.far());
                    pass.drawMultipleIndexed(part, index, type, SECTION, chunkSectionInfos);
                }
            } else {
                pass.drawMultipleIndexed(draws, index, type, SECTION, chunkSectionInfos);
            }
        }
    }
}
