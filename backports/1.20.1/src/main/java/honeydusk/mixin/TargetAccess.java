package honeydusk.mixin;

import com.mojang.blaze3d.pipeline.RenderTarget;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

// a render target of 1.21.1 is its framebuffer and its two textures, swapped whole by honeydusk.budget.WorldScale
@Mixin(RenderTarget.class)
public interface TargetAccess {
    @Accessor("colorTextureId") int honeydusk$color();

    @Accessor("colorTextureId") void honeydusk$color(int texture);

    @Accessor("depthBufferId") int honeydusk$depth();

    @Accessor("depthBufferId") void honeydusk$depth(int texture);
}
