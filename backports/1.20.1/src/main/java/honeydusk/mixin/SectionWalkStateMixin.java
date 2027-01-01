package honeydusk.mixin;

import honeydusk.compat.ReachedSet;
import java.util.LinkedHashSet;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

// the set of a walk's sections keeps them in a list as well
@Mixin(targets = "net.minecraft.client.renderer.LevelRenderer$RenderChunkStorage")
abstract class SectionWalkStateMixin {
    @Redirect(require = 1, method = "<init>", at = @At(value = "NEW", target = "java/util/LinkedHashSet"))
    private LinkedHashSet<?> honeydusk$reached(int size) { return new ReachedSet(size); }
}
