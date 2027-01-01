package honeydusk.compat;

import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.chunk.ChunkSectionLayer;

// The buffers of the section a fluid is being added to, layer by layer, as FluidRenderer.Output gives them from 26.1 on.
// 1.21.11 hands the fluid only the buffer of its own layer, so the section's builders are kept here while it is compiled.
@FunctionalInterface
public interface FluidOutput {
    VertexConsumer getBuilder(ChunkSectionLayer layer);

    ThreadLocal<FluidOutput> CURRENT = new ThreadLocal<>();
    // the builders CURRENT reaches, so the same ones are not wrapped again for every fluid
    ThreadLocal<Object> KEPT = new ThreadLocal<>();

    static FluidOutput current() { return CURRENT.get(); }
}
