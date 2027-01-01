package honeydusk.mixin;

import net.minecraft.client.renderer.ShaderManager;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import java.util.Set;
import honeydusk.shader.AirShader;
import honeydusk.shader.BodyFog;
import honeydusk.shader.CloudShader;
import honeydusk.shader.Glint;
import honeydusk.shader.TerrainShader;
import honeydusk.visuals.PostShaders;

@Mixin(ShaderManager.class)
abstract class ShaderManagerMixin {
    @ModifyArg(method = "loadShader", at = @At(value = "INVOKE", target = "Lcom/google/common/collect/ImmutableMap$Builder;"
            + "put(Ljava/lang/Object;Ljava/lang/Object;)Lcom/google/common/collect/ImmutableMap$Builder;"), index = 1)
    private static Object honeydusk$source(Object shader, Object source) {
        if (!(source instanceof String text)) return source;
        String name = String.valueOf(shader);
        return CloudShader.source(name, AirShader.land(name, TerrainShader.source(name, BodyFog.source(name, Glint.source(name, text)))));
    }

    // In 1.21.11 a shader takes its shared pieces in as it is read, so the globals are set in the whole text above, and any
    // post effect may be loaded: there is nothing of 26.1's checks on effects to pass.
}
