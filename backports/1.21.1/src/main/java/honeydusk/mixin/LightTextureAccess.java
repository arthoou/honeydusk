package honeydusk.mixin;

import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.texture.DynamicTexture;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(LightTexture.class)
public interface LightTextureAccess {
    @Accessor("updateLightTexture") boolean honeydusk$due();

    @Accessor("updateLightTexture") void honeydusk$due(boolean due);

    @Accessor("blockLightRedFlicker") float honeydusk$flicker();

    @Accessor("lightTexture") DynamicTexture honeydusk$texture();

    @Accessor("renderer") GameRenderer honeydusk$renderer();

    @org.spongepowered.asm.mixin.gen.Invoker("calculateDarknessScale") float honeydusk$darkness(net.minecraft.world.entity.LivingEntity entity, float effect, float partialTick);
}
