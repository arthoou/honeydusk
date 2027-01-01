package honeydusk.mixin;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.textures.GpuTexture;
import com.mojang.blaze3d.textures.GpuTextureView;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(RenderTarget.class)
public interface TargetAccess {
    @Accessor("colorTexture") void honeydusk$color(GpuTexture texture);

    @Accessor("colorTextureView") void honeydusk$colorView(GpuTextureView view);

    @Accessor("depthTexture") void honeydusk$depth(GpuTexture texture);

    @Accessor("depthTextureView") void honeydusk$depthView(GpuTextureView view);
}
