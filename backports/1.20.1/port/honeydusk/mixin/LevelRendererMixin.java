package honeydusk.mixin;

import com.llamalad7.mixinextras.sugar.Local;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import it.unimi.dsi.fastutil.objects.ObjectListIterator;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.RenderType;
import honeydusk.compat.ChunkSectionLayer;
import honeydusk.compat.ChunkSectionsToRender;
import net.minecraft.client.renderer.chunk.SectionRenderDispatcher;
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

// 1.21.1 draws the land a layer at a time, each section from a buffer of its own. While the batches are on, the land of the
// frame is gathered with the first layer, as 1.21.5 and later gather it, and each layer is drawn from the shared buffers.
@Mixin(LevelRenderer.class)
abstract class LevelRendererMixin {
    @Shadow @Final private ObjectArrayList<SectionRenderDispatcher.RenderSection> visibleSections;
    @Shadow private SectionRenderDispatcher sectionRenderDispatcher;
    @Unique private ChunkSectionsToRender honeydusk$land;

    @Inject(method = "renderSectionLayer", at = @At("HEAD"), cancellable = true)
    private void honeydusk$batches(RenderType type, double cameraX, double cameraY, double cameraZ, Matrix4f modelView, Matrix4f projection, CallbackInfo info) {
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
            if (batching && sectionRenderDispatcher != null) {
                honeydusk$land = DrawGroups.sections(sectionRenderDispatcher, visibleSections, modelView, net.minecraft.client.Minecraft.getInstance().getTextureManager());
            }
        }
        if (honeydusk$land == null) return;
        honeydusk$land.renderLayer(layer);
        if (this instanceof honeydusk.compat.LayerEvents events) events.honeydusk$afterLayer(type, modelView, projection);
        info.cancel();
    }

    // with the batches switched off the game draws its own sections, those that are not hidden
    @Redirect(method = "renderSectionLayer", at = @At(value = "INVOKE",
            target = "Lit/unimi/dsi/fastutil/objects/ObjectArrayList;listIterator(I)Lit/unimi/dsi/fastutil/objects/ObjectListIterator;"))
    private ObjectListIterator<SectionRenderDispatcher.RenderSection> honeydusk$shown(ObjectArrayList<SectionRenderDispatcher.RenderSection> all, int from,
                                                                                    @Local(argsOnly = true) RenderType type) {
        return SectionCulling.shown(all, type == RenderType.solid(), from);
    }
}
