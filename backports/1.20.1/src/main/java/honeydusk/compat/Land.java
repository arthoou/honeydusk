package honeydusk.compat;

import honeydusk.gpu.GpuBuffer;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.VertexFormat;
import java.nio.ByteBuffer;
import honeydusk.compat.ChunkSectionLayer;
import net.minecraft.client.renderer.chunk.ChunkRenderDispatcher;

// The land of 1.21.1 keeps each section in buffers of its own. Honeydusk draws it from shared buffers, the way the game does
// from 26.1 on, so long runs of sections are drawn without a buffer changing between them. While its batches are on, the
// meshes go to these buffers instead of the game's. 1.21.1 never closes a mesh: one that gives way, or that was built and
// never shown, is let go here, always on the render thread.
public final class Land {
    private static final ChunkSectionLayer[] LAYERS = ChunkSectionLayer.values();
    @SuppressWarnings("unchecked")
    private static final Arena<ChunkRenderDispatcher.CompiledChunk>[] VERTICES = new Arena[LAYERS.length], INDICES = new Arena[LAYERS.length];
    private static boolean shared = honeydusk.HoneyduskOptions.terrainBatching();

    static {
        for (var layer : LAYERS) {
            long step = layer == ChunkSectionLayer.TRIPWIRE ? 1L << 20 : translucent(layer) ? 8L << 20 : 32L << 20;
            VERTICES[layer.ordinal()] = new Arena<>("Honeydusk land vertices " + layer.label(), GpuBuffer.USAGE_VERTEX, step);
            INDICES[layer.ordinal()] = new Arena<>("Honeydusk land indices " + layer.label(), GpuBuffer.USAGE_INDEX, 4L << 20);
        }
    }

    private Land() {}

    public interface Mesh {
        SectionDraw[] honeydusk$draws();
        // whether this mesh went to the shared buffers
        boolean honeydusk$shared();
        void honeydusk$shared(boolean shared);
        // let go of: nothing more of it is kept
        boolean honeydusk$dropped();
        void honeydusk$dropped(boolean dropped);
    }

    private static final java.util.Queue<ChunkRenderDispatcher.CompiledChunk> LET_GO = new java.util.concurrent.ConcurrentLinkedQueue<>();

    // from any thread: the mesh is let go of when the render thread next tidies the buffers
    public static void dropLater(ChunkRenderDispatcher.CompiledChunk mesh) {
        if (mesh instanceof Mesh shared && shared.honeydusk$shared()) LET_GO.add(mesh);
    }

    // the mesh a build on this thread is making, while it hands its layers on
    private static final ThreadLocal<ChunkRenderDispatcher.CompiledChunk> BUILDING = new ThreadLocal<>();

    public static void building(ChunkRenderDispatcher.CompiledChunk mesh) { BUILDING.set(mesh); }

    public static ChunkRenderDispatcher.CompiledChunk building() { return BUILDING.get(); }

    // whether new meshes go to the shared buffers
    public static boolean shared() { return shared; }

    public static void shared(boolean on) { shared = on; }

    public static boolean translucent(ChunkSectionLayer layer) { return layer.sortOnUpload(); }

    public static VertexFormat format(ChunkSectionLayer layer) { return layer.pipeline().getVertexFormat(); }

    public static SectionDraw draw(ChunkRenderDispatcher.CompiledChunk mesh, ChunkSectionLayer layer) {
        return mesh instanceof Mesh shared && shared.honeydusk$shared() ? shared.honeydusk$draws()[layer.ordinal()] : null;
    }

    public static RenderSectionBufferSlice slice(ChunkRenderDispatcher.CompiledChunk mesh, ChunkSectionLayer layer) {
        var vertices = VERTICES[layer.ordinal()].get(mesh);
        if (vertices == null) return null;
        var indices = INDICES[layer.ordinal()].get(mesh);
        return new RenderSectionBufferSlice(vertices.buffer(), vertices.offset(), indices == null ? null : indices.buffer(), indices == null ? 0L : indices.offset());
    }

    // the game's call: puts a layer of a mesh in the shared buffers
    public static void upload(ChunkRenderDispatcher.CompiledChunk mesh, ChunkSectionLayer layer, BufferBuilder.RenderedBuffer data) {
        if (((Mesh) mesh).honeydusk$dropped()) return;
        var draws = ((Mesh) mesh).honeydusk$draws();
        int slot = layer.ordinal();
        var vertices = data.vertexBuffer();
        VERTICES[slot].put(mesh, vertices, format(layer).getVertexSize());
        // 1.20.1 hands an empty slice where the indices run in order
        ByteBuffer indices = data.drawState().sequentialIndex() ? null : data.indexBuffer();
        var type = data.drawState().indexType();
        if (indices != null) INDICES[slot].put(mesh, indices, type.bytes);
        else INDICES[slot].remove(mesh);
        draws[slot] = new SectionDraw(data.drawState().indexCount(), type, indices != null);
        honeydusk.render.TerrainBatches.bufferWritten();
    }

    // new indices after the faces of a translucent layer were put in a new order
    public static void indices(ChunkRenderDispatcher.CompiledChunk mesh, ChunkSectionLayer layer, ByteBuffer indices) {
        var draw = ((Mesh) mesh).honeydusk$draws()[layer.ordinal()];
        if (draw == null) return;
        INDICES[layer.ordinal()].put(mesh, indices, draw.indexType().bytes);
        ((Mesh) mesh).honeydusk$draws()[layer.ordinal()] = new SectionDraw(draw.indexCount(), draw.indexType(), true);
        honeydusk.render.TerrainBatches.bufferWritten();
    }

    public static void drop(ChunkRenderDispatcher.CompiledChunk mesh) {
        ((Mesh) mesh).honeydusk$dropped(true);
        java.util.Arrays.fill(((Mesh) mesh).honeydusk$draws(), null);
        for (int slot = 0; slot < LAYERS.length; slot++) {
            VERTICES[slot].remove(mesh);
            INDICES[slot].remove(mesh);
        }
    }

    // nothing to wait for: the meshes are written on the render thread as they come
    public static void lock(ChunkRenderDispatcher dispatcher) {}

    public static void unlock(ChunkRenderDispatcher dispatcher) {}

    public static void upload(ChunkRenderDispatcher dispatcher) {
        for (ChunkRenderDispatcher.CompiledChunk mesh; (mesh = LET_GO.poll()) != null; ) drop(mesh);
        for (int slot = 0; slot < LAYERS.length; slot++) {
            VERTICES[slot].tidy();
            INDICES[slot].tidy();
        }
    }

    public static void close() {
        for (int slot = 0; slot < LAYERS.length; slot++) {
            VERTICES[slot].close();
            INDICES[slot].close();
        }
    }
}
