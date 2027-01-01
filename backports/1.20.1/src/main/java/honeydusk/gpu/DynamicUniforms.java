package honeydusk.gpu;

import honeydusk.render.ChunkSectionInfo;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.List;
import org.joml.Matrix4f;
import org.joml.Matrix4fc;
import org.joml.Vector3fc;
import org.joml.Vector4fc;
import org.lwjgl.system.MemoryStack;

// the uniform blocks that change from draw to draw, written into a ring for the frame
public final class DynamicUniforms {
    // mat4 ModelViewMat; vec4 ColorModulator; vec3 ModelOffset; mat4 TextureMat
    private static final int TRANSFORM_SIZE = 64 + 16 + 16 + 64;
    // mat4 ModelViewMat; float ChunkVisibility; ivec2 TextureSize; ivec3 ChunkPosition
    private static final int SECTION_SIZE = 64 + 16 + 16;

    private final FrameRing ring = new FrameRing("Honeydusk dynamic uniforms", GpuBuffer.USAGE_UNIFORM, 2L << 20);

    private ByteBuffer sectionData;

    public GpuBufferSlice writeTransform(Matrix4fc modelView, Vector4fc color, Vector3fc offset, Matrix4fc texture) {
        try (MemoryStack stack = MemoryStack.stackPush()) {
            var data = Std140Builder.onStack(stack, TRANSFORM_SIZE).putMat4f(modelView).putVec4(color).putVec3(offset).putMat4f(texture == null ? new Matrix4f() : texture).get();
            long at = ring.put(data, Gpu.uniformAlignment());
            return ring.buffer.slice(at, TRANSFORM_SIZE);
        }
    }

    // All sections of a draw share the matrix and atlas. Upload one aligned batch instead of
    // rebinding and flushing the mapped buffer once for every visible section.
    public GpuBufferSlice[] writeChunkSections(List<ChunkSectionInfo> sections, Matrix4fc view, int width, int height) {
        var slices = new GpuBufferSlice[sections.size()];
        if (slices.length == 0) return slices;
        int alignment = Gpu.uniformAlignment();
        int stride = (SECTION_SIZE + alignment - 1) / alignment * alignment;
        int bytes = Math.multiplyExact(stride, slices.length);
        if (sectionData == null || sectionData.capacity() < bytes) {
            sectionData = ByteBuffer.allocateDirect(Math.max(65536, bytes + bytes / 2)).order(ByteOrder.nativeOrder());
        }
        sectionData.clear().limit(bytes);
        for (int i = 0; i < slices.length; i++) {
            var section = sections.get(i);
            sectionData.position(i * stride);
            Std140Builder.intoBuffer(sectionData).putMat4f(view).putFloat(section.visibility())
                    .putIVec2(width, height).putIVec3(section.x(), section.y(), section.z());
        }
        sectionData.position(0);
        long start = ring.put(sectionData, alignment);
        for (int i = 0; i < slices.length; i++) slices[i] = ring.buffer.slice(start + i * stride, SECTION_SIZE);
        return slices;
    }

    // any other block written for one frame
    public GpuBufferSlice write(java.nio.ByteBuffer data) {
        long at = ring.put(data, Gpu.uniformAlignment());
        return ring.buffer.slice(at, data.remaining());
    }

    void frame() { ring.frame(); }
}
