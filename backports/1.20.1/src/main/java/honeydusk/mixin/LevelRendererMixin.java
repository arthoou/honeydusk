package honeydusk.mixin;

import com.llamalad7.mixinextras.sugar.Local;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import it.unimi.dsi.fastutil.objects.ObjectListIterator;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.RenderType;
import honeydusk.compat.ChunkSectionLayer;
import honeydusk.compat.ChunkSectionsToRender;
import net.minecraft.client.renderer.chunk.ChunkRenderDispatcher;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import honeydusk.HoneyduskOptions;
import honeydusk.render.DrawGroups;
import honeydusk.render.SectionCulling;

// 1.20.1 draws the land a layer at a time, each section from a buffer of its own, as 1.21.1 does. While the batches are on, the land of the
// frame is gathered with the first layer, as 1.21.5 and later gather it, and each layer is drawn from the shared buffers.
@Mixin(LevelRenderer.class)
abstract class LevelRendererMixin {
    @org.spongepowered.asm.mixin.Unique private static final it.unimi.dsi.fastutil.objects.ObjectArrayList<net.minecraft.client.renderer.LevelRenderer.RenderChunkInfo> honeydusk$SHOWN = new it.unimi.dsi.fastutil.objects.ObjectArrayList<>();

    @Shadow @Final private ObjectArrayList<LevelRenderer.RenderChunkInfo> renderChunksInFrustum;
    @Shadow private ChunkRenderDispatcher chunkRenderDispatcher;
    @Unique private ChunkSectionsToRender honeydusk$land;

    // 1.20.1 turns the view in the pose it hands over, where 1.21.1 hands over the turn itself
    @Inject(method = "renderChunkLayer", at = @At("HEAD"), cancellable = true)
    private void honeydusk$batches(RenderType type, com.mojang.blaze3d.vertex.PoseStack pose, double cameraX, double cameraY, double cameraZ, Matrix4f projection,
                                   CallbackInfo info) {
        var modelView = pose.last().pose();
        var layer = ChunkSectionLayer.of(type);
        if (layer == null) return;
        if (layer == ChunkSectionLayer.SOLID) {
            honeydusk$land = null;
            // the meshes go to the shared buffers while the batches are on; a switch builds them all again where they belong now
            boolean batching = HoneyduskOptions.terrainBatching();
            if (batching != honeydusk.compat.Land.shared()) {
                honeydusk.compat.Land.shared(batching);
                ((LevelRenderer) (Object) this).allChanged();
            }
            if (batching && chunkRenderDispatcher != null) {
                honeydusk$land = DrawGroups.sections(chunkRenderDispatcher, honeydusk.compat.Visible.SECTIONS, modelView, net.minecraft.client.Minecraft.getInstance().getTextureManager());
            }
        }
        if (honeydusk$land == null) return;
        honeydusk$land.renderLayer(layer);
        if (this instanceof honeydusk.compat.LayerEvents events) events.honeydusk$afterLayer(type, modelView, projection);
        info.cancel();
    }

    // with the batches switched off the game draws its own sections, those that are not hidden
    @Redirect(method = "renderChunkLayer", require = 1, at = @At(value = "INVOKE",
            target = "Lit/unimi/dsi/fastutil/objects/ObjectArrayList;listIterator(I)Lit/unimi/dsi/fastutil/objects/ObjectListIterator;"))
    private ObjectListIterator<LevelRenderer.RenderChunkInfo> honeydusk$shown(ObjectArrayList<LevelRenderer.RenderChunkInfo> all, int from,
                                                                               @Local(argsOnly = true) RenderType type) {
        if (all != renderChunksInFrustum) return all.listIterator(from);
        var shown = honeydusk.compat.Visible.infos(SectionCulling.shownList(honeydusk.compat.Visible.SECTIONS, type == RenderType.solid()), honeydusk$SHOWN);
        return shown.listIterator(from == 0 ? 0 : shown.size());
    }
}
