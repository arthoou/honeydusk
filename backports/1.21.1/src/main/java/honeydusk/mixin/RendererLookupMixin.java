package honeydusk.mixin;

import java.util.Map;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;
import honeydusk.render.RendererSlot;

@Mixin(EntityRenderDispatcher.class)
abstract class RendererLookupMixin {
    // the exact method: the trailing * quantifier made the selector fail to resolve in some production loaders
    @Redirect(require = 0, method = "getRenderer(Lnet/minecraft/world/entity/Entity;)Lnet/minecraft/client/renderer/entity/EntityRenderer;",
            at = @At(value = "INVOKE", target = "Ljava/util/Map;get(Ljava/lang/Object;)Ljava/lang/Object;"))
    private Object honeydusk$find(Map<?, ?> table, Object key) {
        if (!(key instanceof RendererSlot slot)) return table.get(key);
        Object renderer = slot.honeydusk$renderer(table);
        if (renderer == null) {
            renderer = table.get(key);
            if (renderer != null) slot.honeydusk$renderer(table, renderer);
        }
        return renderer;
    }
}
