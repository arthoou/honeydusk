package honeydusk.mixin;

import com.mojang.blaze3d.textures.GpuTextureView;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(LightTexture.class)
public interface LightTextureAccess {
    @Accessor("updateLightTexture") boolean honeydusk$due();

    @Accessor("updateLightTexture") void honeydusk$due(boolean due);

    @Accessor("blockLightRedFlicker") float honeydusk$flicker();

    @Accessor("textureView") GpuTextureView honeydusk$view();

    @Accessor("renderer") GameRenderer honeydusk$renderer();

    @Invoker("calculateDarknessScale") float honeydusk$darkness(LivingEntity entity, float effect, float partialTick);
}
