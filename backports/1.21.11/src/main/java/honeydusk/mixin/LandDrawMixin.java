package honeydusk.mixin;

import com.mojang.blaze3d.buffers.GpuBuffer;
import com.mojang.blaze3d.buffers.GpuBufferSlice;
import com.mojang.blaze3d.opengl.GlBuffer;
import com.mojang.blaze3d.opengl.GlCommandEncoder;
import com.mojang.blaze3d.opengl.GlDevice;
import com.mojang.blaze3d.opengl.GlRenderPass;
import com.mojang.blaze3d.opengl.GlRenderPipeline;
import com.mojang.blaze3d.opengl.Uniform;
import com.mojang.blaze3d.systems.RenderPass;
import com.mojang.blaze3d.vertex.VertexFormat;
import honeydusk.compat.MultiDraw;
import honeydusk.render.SectionRuns;
import java.util.Collection;
import org.lwjgl.opengl.GL31;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// The runs of the land lie in shared buffers and each names its first vertex, which a draw of 1.21.11 cannot carry, so the
// encoder draws them itself: the place of a section is bound once for its run, as the game does it from 26.1 on, and the runs
// of a section go out together (see honeydusk.compat.MultiDraw).
@Mixin(GlCommandEncoder.class)
abstract class LandDrawMixin {
    @Shadow private boolean trySetup(GlRenderPass pass, Collection<String> uniforms) { throw new AssertionError(); }

    @Shadow protected abstract GlDevice getDevice();

    @Shadow private void drawFromBuffers(GlRenderPass pass, int baseVertex, int firstIndex, int indexCount, VertexFormat.IndexType type,
                                         GlRenderPipeline pipeline, int instances) { throw new AssertionError(); }

    // each run on its own, kept for measuring against
    private void one(GlRenderPass pass, SectionRuns runs, GpuBuffer sharedIndex, VertexFormat.IndexType sharedType, int binding, GpuBufferSlice[] places,
                     GlRenderPipeline pipeline) {
        var fallback = sharedType == null ? VertexFormat.IndexType.SHORT : sharedType;
        runs.each((vertex, index, type, firstIndex, indexCount, baseVertex, section) -> {
            var used = type == null ? fallback : type;
            pass.setIndexBuffer(index == null ? sharedIndex : index, used);
            pass.setVertexBuffer(0, vertex);
            if (section >= 0 && binding >= 0) {
                var place = places[section];
                GL31.glBindBufferRange(GL31.GL_UNIFORM_BUFFER, binding, ((GlBufferAccess) (GlBuffer) place.buffer()).honeydusk$handle(), place.offset(), place.length());
            }
            drawFromBuffers(pass, baseVertex, firstIndex, indexCount, used, pipeline, 1);
        });
    }

    @Inject(method = "executeDrawMultiple", at = @At("HEAD"), cancellable = true)
    private <T> void honeydusk$runs(GlRenderPass pass, Collection<RenderPass.Draw<T>> draws, GpuBuffer sharedIndex, VertexFormat.IndexType sharedType,
                                    Collection<String> uniforms, T argument, CallbackInfo info) {
        if (!((Object) draws instanceof SectionRuns runs)) return;
        info.cancel();
        if (!trySetup(pass, uniforms)) return;
        var pipeline = ((GlRenderPassAccess) pass).honeydusk$pipeline();
        int binding = pipeline.program().getUniform("ChunkSection") instanceof Uniform.Ubo ubo ? ubo.blockBinding() : -1;
        if (!MultiDraw.on) {
            one(pass, runs, sharedIndex, sharedType, binding, (GpuBufferSlice[]) argument, pipeline);
            return;
        }
        var info2 = pipeline.info();
        var batch = MultiDraw.INSTANCE;
        batch.begin(getDevice().vertexArrayCache(), info2.getVertexFormat(), info2.getVertexFormatMode(), binding, (GpuBufferSlice[]) argument, sharedIndex, sharedType);
        runs.walk(batch);
        batch.end();
    }
}
