package honeydusk.mixin;

import honeydusk.render.EntityPace;
import honeydusk.render.SeenSections;
import honeydusk.render.TerrainBatches;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import it.unimi.dsi.fastutil.objects.ObjectListIterator;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.chunk.ChunkRenderDispatcher.RenderChunk;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LevelRenderer.class)
abstract class EntityCullMixin {
    @org.spongepowered.asm.mixin.Unique private static final it.unimi.dsi.fastutil.objects.ObjectArrayList<net.minecraft.client.renderer.LevelRenderer.RenderChunkInfo> honeydusk$HOLDERS = new it.unimi.dsi.fastutil.objects.ObjectArrayList<>();

    @Shadow @Final private ObjectArrayList<LevelRenderer.RenderChunkInfo> renderChunksInFrustum;

    @Shadow
    public abstract boolean isChunkCompiled(BlockPos pos);

    @Redirect(require = 1, method = "renderLevel", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/entity/EntityRenderDispatcher;shouldRender(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/client/renderer/culling/Frustum;DDD)Z"))
    private boolean honeydusk$inSight(EntityRenderDispatcher dispatcher, Entity entity, Frustum frustum, double x, double y, double z) {
        if (SeenSections.hides(entity) || !dispatcher.shouldRender(entity, frustum, x, y, z)) return false;
        var player = Minecraft.getInstance().player;
        if (player != null && entity.hasIndirectPassenger(player)) return true;
        // a creature the game is about to leave out anyway keeps no pose
        var at = entity.blockPosition();
        if (!entity.level().isOutsideBuildHeight(at.getY()) && !isChunkCompiled(at)) return true;
        return !EntityPace.keeps(entity, x, y, z);
    }

    // the block entities of the sections in sight: the game's list, with what Honeydusk keeps drawing outside it
    @Redirect(require = 1, method = "renderLevel", at = @At(value = "INVOKE",
            target = "Lit/unimi/dsi/fastutil/objects/ObjectArrayList;iterator()Lit/unimi/dsi/fastutil/objects/ObjectListIterator;"))
    private ObjectListIterator<LevelRenderer.RenderChunkInfo> honeydusk$holders(ObjectArrayList<LevelRenderer.RenderChunkInfo> visible) {
        return visible == renderChunksInFrustum ? honeydusk.compat.Visible.infos(TerrainBatches.withBlockEntities(honeydusk.compat.Visible.SECTIONS), honeydusk$HOLDERS).iterator() : visible.iterator();
    }
}
