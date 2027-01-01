package honeydusk.gpu;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.vertex.VertexFormat;
import honeydusk.render.SectionRuns;
import java.util.Collection;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Supplier;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL14;
import org.lwjgl.opengl.GL15;
import org.lwjgl.opengl.GL30;
import org.lwjgl.opengl.GL31;
import org.lwjgl.opengl.GL32;
import org.lwjgl.opengl.GL33;
import org.lwjgl.opengl.KHRDebug;

// A pass of honeydusk.gpu: it draws into one colour and/or one depth texture. Every change it makes to the card's state goes
// through the game's GlStateManager, so the game's own idea of that state stays true, and closing it puts back what the
// game's next draw takes for granted.
final class GlRenderPass implements RenderPass {
    private final GlCommandEncoder encoder;
    private final boolean changedFramebuffer, changedViewport;
    private final int previousFramebuffer;
    private final int previousX, previousY, previousWidth, previousHeight;
    private RenderPipeline pipeline;
    private GlProgram program;
    private final GpuBuffer[] vertices = new GpuBuffer[1];
    private GpuBuffer indices;
    private VertexFormat.IndexType indexType;
    private final Map<String, GpuBufferSlice> uniforms = new HashMap<>();
    private final Map<String, GpuTextureView> textures = new HashMap<>();
    private final Map<String, GpuSampler> samplers = new HashMap<>();
    private boolean scissor;
    private int scissorX, scissorY, scissorWidth, scissorHeight;
    private int highestUnit = -1;
    // the units a texel buffer was bound to, put back when the pass closes
    private long texelUnits;
    private boolean closed;

    GlRenderPass(GlCommandEncoder encoder, GpuTextureView color, GpuTextureView depth) {
        this.encoder = encoder;
        previousFramebuffer = GL11.glGetInteger(GL30.GL_DRAW_FRAMEBUFFER_BINDING);
        // Minecraft tracks the viewport. Asking GL for it in each terrain layer stalls threaded drivers.
        previousX = GlStateManager.Viewport.x();
        previousY = GlStateManager.Viewport.y();
        previousWidth = GlStateManager.Viewport.width();
        previousHeight = GlStateManager.Viewport.height();
        var main = net.minecraft.client.Minecraft.getInstance().getMainRenderTarget();
        boolean onMain = color != null && depth != null && main != null && color.baseMipLevel() == 0
                && ((GlTexture) color.texture()).id == main.getColorTextureId()
                && ((GlTexture) depth.texture()).id == main.getDepthTextureId();
        changedFramebuffer = !onMain || previousFramebuffer != main.frameBufferId;
        if (changedFramebuffer) GlStateManager._glBindFramebuffer(GL30.GL_FRAMEBUFFER, onMain ? main.frameBufferId : Framebuffers.of(color, depth));
        var sized = color != null ? color : depth;
        int width = sized.getWidth(0), height = sized.getHeight(0);
        changedViewport = previousX != 0 || previousY != 0 || previousWidth != width || previousHeight != height;
        if (changedViewport) GlStateManager._viewport(0, 0, width, height);
    }

    @Override
    public void pushDebugGroup(Supplier<String> label) {
        if (Gpu.caps().debugLabels) KHRDebug.glPushDebugGroup(KHRDebug.GL_DEBUG_SOURCE_APPLICATION, 0, label.get());
    }

    @Override
    public void popDebugGroup() {
        if (Gpu.caps().debugLabels) KHRDebug.glPopDebugGroup();
    }

    @Override
    public void setPipeline(RenderPipeline pipeline) {
        if (this.pipeline == pipeline) return;
        this.pipeline = pipeline;
        program = GlProgram.of(pipeline);
    }

    @Override
    public void bindTexture(String name, GpuTextureView view, GpuSampler sampler) {
        if (view == null) {
            textures.remove(name);
            samplers.remove(name);
            return;
        }
        textures.put(name, view);
        samplers.put(name, sampler);
    }

    @Override public void setUniform(String name, GpuBuffer buffer) { uniforms.put(name, buffer.slice()); }

    @Override public void setUniform(String name, GpuBufferSlice slice) { uniforms.put(name, slice); }

    @Override
    public void enableScissor(int x, int y, int width, int height) {
        scissor = true;
        scissorX = x;
        scissorY = y;
        scissorWidth = width;
        scissorHeight = height;
    }

    @Override public void disableScissor() { scissor = false; }

    @Override public void setVertexBuffer(int slot, GpuBuffer buffer) { vertices[slot] = buffer; }

    @Override
    public void setIndexBuffer(GpuBuffer buffer, VertexFormat.IndexType type) {
        indices = buffer;
        indexType = type;
    }

    // puts the card in the pipeline's state and binds what the shaders read; false when nothing can be drawn
    private boolean setup() {
        if (pipeline == null || program == null) return false;
        GlStateManager._glUseProgram(program.id);
        Gpu.stateTouched();
        if (pipeline.getDepthTestFunction() == DepthTestFunction.NO_DEPTH_TEST) GlStateManager._disableDepthTest();
        else {
            GlStateManager._enableDepthTest();
            GlStateManager._depthFunc(switch (pipeline.getDepthTestFunction()) {
                case EQUAL_DEPTH_TEST -> GL11.GL_EQUAL;
                case LESS_DEPTH_TEST -> GL11.GL_LESS;
                case GREATER_DEPTH_TEST -> GL11.GL_GREATER;
                default -> GL11.GL_LEQUAL;
            });
        }
        GlStateManager._depthMask(pipeline.isWriteDepth());
        var blend = pipeline.getBlendFunction();
        if (blend.isPresent()) {
            GlStateManager._enableBlend();
            var function = blend.get();
            GlStateManager._blendFuncSeparate(function.sourceColor().gl, function.destColor().gl, function.sourceAlpha().gl, function.destAlpha().gl);
        } else GlStateManager._disableBlend();
        if (pipeline.isCull()) GlStateManager._enableCull();
        else GlStateManager._disableCull();
        GlStateManager._polygonMode(GL11.GL_FRONT_AND_BACK, pipeline.getPolygonMode() == PolygonMode.WIREFRAME ? GL11.GL_LINE : GL11.GL_FILL);
        if (pipeline.getDepthBiasScaleFactor() != 0.0f || pipeline.getDepthBiasConstant() != 0.0f) {
            GlStateManager._enablePolygonOffset();
            GlStateManager._polygonOffset(pipeline.getDepthBiasScaleFactor(), pipeline.getDepthBiasConstant());
        } else GlStateManager._disablePolygonOffset();
        if (pipeline.getColorLogic() == LogicOp.OR_REVERSE) {
            GlStateManager._enableColorLogicOp();
            GlStateManager._logicOp(GL11.GL_OR_REVERSE);
        } else GlStateManager._disableColorLogicOp();
        GlStateManager._colorMask(pipeline.isWriteColor(), pipeline.isWriteColor(), pipeline.isWriteColor(), pipeline.isWriteAlpha());
        if (scissor) {
            GlStateManager._enableScissorTest();
            GlStateManager._scissorBox(scissorX, scissorY, scissorWidth, scissorHeight);
        } else GlStateManager._disableScissorTest();
        for (var entry : program.blocks.entrySet()) {
            var slice = uniforms.get(entry.getKey());
            if (slice == null) continue;
            GL30.glBindBufferRange(GL31.GL_UNIFORM_BUFFER, entry.getValue(), ((GlBuffer) slice.buffer()).handle, slice.offset(), slice.length());
        }
        for (var entry : program.samplers.entrySet()) {
            var view = textures.get(entry.getKey());
            int unit = entry.getValue();
            GlStateManager._activeTexture(org.lwjgl.opengl.GL13.GL_TEXTURE0 + unit);
            // a buffer read as a texture (a texel buffer uniform of the pipeline)
            var texel = view == null ? uniforms.get(entry.getKey()) : null;
            if (texel != null) {
                GL11.glBindTexture(GL31.GL_TEXTURE_BUFFER, Gpu.texelTexture((GlBuffer) texel.buffer(), texelFormat(entry.getKey())));
                texelUnits |= 1L << unit;
                highestUnit = Math.max(highestUnit, unit);
                continue;
            }
            if (view == null) {
                GlStateManager._bindTexture(0);
                continue;
            }
            GlStateManager._bindTexture(((GlTexture) view.texture()).id);
            var sampler = samplers.get(entry.getKey());
            GL33.glBindSampler(unit, sampler == null ? 0 : sampler.id);
            highestUnit = Math.max(highestUnit, unit);
            // a view of a part of a texture's mipmaps only reads those (the game's own textures are left as they are)
            if (((GlTexture) view.texture()).owned()) GL11.glTexParameteri(GL11.GL_TEXTURE_2D, org.lwjgl.opengl.GL12.GL_TEXTURE_BASE_LEVEL, view.baseMipLevel());
            if (((GlTexture) view.texture()).owned()) GL11.glTexParameteri(GL11.GL_TEXTURE_2D, org.lwjgl.opengl.GL12.GL_TEXTURE_MAX_LEVEL, view.baseMipLevel() + view.mipLevels() - 1);
        }
        GlStateManager._activeTexture(org.lwjgl.opengl.GL13.GL_TEXTURE0);
        if (vertices[0] != null) VertexArrays.bind(pipeline.getVertexFormat(), (GlBuffer) vertices[0]);
        return true;
    }

    boolean usesBlock(String name) {
        return program == null || program.blocks.containsKey(name);
    }

    private int mode() { return Gpu.mode(pipeline.getVertexFormatMode()); }

    private TextureFormat texelFormat(String name) {
        for (var uniform : pipeline.getUniforms()) if (uniform.name().equals(name) && uniform.textureFormat() != null) return uniform.textureFormat();
        return TextureFormat.RED8I;
    }

    @Override
    public void drawIndexed(int baseVertex, int firstIndex, int indexCount, int instances) {
        if (indices == null || !setup()) return;
        if (vertices[0] == null) {
            // Clouds fetch their faces from a texel buffer using gl_VertexID.
            if (pipeline.getVertexFormat() != Gpu.EMPTY_FORMAT) return;
            GlStateManager._glBindVertexArray(Gpu.emptyArray());
        }
        GL15.glBindBuffer(GL15.GL_ELEMENT_ARRAY_BUFFER, ((GlBuffer) indices).handle);
        long offset = (long) firstIndex * indexType.bytes;
        if (instances > 1) GL32.glDrawElementsInstancedBaseVertex(mode(), indexCount, indexType.asGLType, offset, instances, baseVertex);
        else GL32.glDrawElementsBaseVertex(mode(), indexCount, indexType.asGLType, offset, baseVertex);
    }

    @Override
    @SuppressWarnings({"unchecked", "rawtypes"})
    public <T> void drawMultipleIndexed(Collection<Draw<T>> draws, GpuBuffer sharedIndex, VertexFormat.IndexType sharedType, Collection<String> names, T argument) {
        if (!setup()) return;
        // the land comes as runs that know their first vertex: drawn together, a section's runs in one call
        if ((Object) draws instanceof SectionRuns runs) {
            int binding = program.blocks.getOrDefault("ChunkSection", -1);
            if (!MultiDraw.on) {
                one(runs, binding, (GpuBufferSlice[]) argument, sharedIndex, sharedType);
                return;
            }
            var batch = MultiDraw.INSTANCE;
            batch.begin(pipeline.getVertexFormat(), mode(), binding, (GpuBufferSlice[]) argument, sharedIndex, sharedType);
            runs.walk(batch);
            batch.end();
            return;
        }
        var fallback = sharedType == null ? VertexFormat.IndexType.SHORT : sharedType;
        for (var draw : draws) {
            var type = draw.indexType() == null ? fallback : draw.indexType();
            var index = draw.indexBuffer() == null ? sharedIndex : draw.indexBuffer();
            if (draw.uniformUploaderConsumer() != null) {
                ((java.util.function.BiConsumer) draw.uniformUploaderConsumer()).accept(argument, (RenderPass.UniformUploader) (name, slice) -> {
                    Integer binding = program.blocks.get(name);
                    if (binding != null) GL30.glBindBufferRange(GL31.GL_UNIFORM_BUFFER, binding, ((GlBuffer) slice.buffer()).handle, slice.offset(), slice.length());
                });
            }
            VertexArrays.bind(pipeline.getVertexFormat(), (GlBuffer) draw.vertexBuffer());
            GL15.glBindBuffer(GL15.GL_ELEMENT_ARRAY_BUFFER, ((GlBuffer) index).handle);
            GL11.glDrawElements(mode(), draw.indexCount(), type.asGLType, (long) draw.firstIndex() * type.bytes);
        }
    }

    // the runs of the land one draw each
    private void one(SectionRuns runs, int binding, GpuBufferSlice[] places, GpuBuffer sharedIndex, VertexFormat.IndexType sharedType) {
        var fallback = sharedType == null ? VertexFormat.IndexType.SHORT : sharedType;
        runs.each((vertex, index, type, firstIndex, indexCount, baseVertex, section) -> {
            var used = type == null ? fallback : type;
            if (section >= 0 && binding >= 0) {
                var place = places[section];
                GL30.glBindBufferRange(GL31.GL_UNIFORM_BUFFER, binding, ((GlBuffer) place.buffer()).handle, place.offset(), place.length());
            }
            VertexArrays.bind(pipeline.getVertexFormat(), (GlBuffer) vertex);
            GL15.glBindBuffer(GL15.GL_ELEMENT_ARRAY_BUFFER, ((GlBuffer) (index == null ? sharedIndex : index)).handle);
            org.lwjgl.opengl.GL32.glDrawElementsBaseVertex(mode(), indexCount, used.asGLType, (long) firstIndex * used.bytes, baseVertex);
        });
    }

    @Override
    public void draw(int firstVertex, int vertexCount) {
        if (!setup()) return;
        if (vertices[0] == null) {
            // a pass with no vertices (a screen quad made in the shader) still needs a vertex array bound
            GlStateManager._glBindVertexArray(Gpu.emptyArray());
        }
        GL11.glDrawArrays(mode(), firstVertex, vertexCount);
    }

    @Override
    public void close() {
        if (closed) return;
        closed = true;
        for (int unit = 0; unit <= highestUnit; unit++) {
            GL33.glBindSampler(unit, 0);
            if ((texelUnits >> unit & 1L) != 0L) {
                GlStateManager._activeTexture(org.lwjgl.opengl.GL13.GL_TEXTURE0 + unit);
                GL11.glBindTexture(GL31.GL_TEXTURE_BUFFER, 0);
            }
        }
        GlStateManager._glBindVertexArray(0);
        GlStateManager._disableScissorTest();
        GlStateManager._colorMask(true, true, true, true);
        GlStateManager._depthMask(true);
        if (pipeline != null && pipeline.getDepthTestFunction() == DepthTestFunction.GREATER_DEPTH_TEST) {
            GlStateManager._depthFunc(GL11.GL_LEQUAL);
            GlStateManager._enableCull();
        }
        GlStateManager._disablePolygonOffset();
        GlStateManager._disableColorLogicOp();
        GlStateManager._polygonMode(GL11.GL_FRONT_AND_BACK, GL11.GL_FILL);
        if (changedFramebuffer) GlStateManager._glBindFramebuffer(GL30.GL_FRAMEBUFFER, previousFramebuffer);
        if (changedViewport) GlStateManager._viewport(previousX, previousY, previousWidth, previousHeight);
        Gpu.restoreGameState();
        encoder.closed(this);
    }

    static int unused() { return GL14.GL_FUNC_ADD; }
}
