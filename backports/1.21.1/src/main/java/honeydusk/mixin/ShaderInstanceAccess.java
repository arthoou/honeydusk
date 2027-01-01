package honeydusk.mixin;

import net.minecraft.client.renderer.ShaderInstance;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

// after a pass of honeydusk.gpu the game's shaders must bind their program again (see honeydusk.gpu.Gpu)
@Mixin(ShaderInstance.class)
public interface ShaderInstanceAccess {
    @Accessor("lastProgramId") static void honeydusk$lastProgram(int id) { throw new AssertionError(); }

    @Accessor("lastAppliedShader") static void honeydusk$lastShader(ShaderInstance shader) { throw new AssertionError(); }
}
