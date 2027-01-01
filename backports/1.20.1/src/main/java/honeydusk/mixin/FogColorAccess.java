package honeydusk.mixin;

import net.minecraft.client.renderer.FogRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(FogRenderer.class)
public interface FogColorAccess {
    @Accessor("fogRed") static float honeydusk$red() { throw new AssertionError(); }

    @Accessor("fogGreen") static float honeydusk$green() { throw new AssertionError(); }

    @Accessor("fogBlue") static float honeydusk$blue() { throw new AssertionError(); }

    @Accessor("fogRed") static void honeydusk$red(float red) { throw new AssertionError(); }

    @Accessor("fogGreen") static void honeydusk$green(float green) { throw new AssertionError(); }

    @Accessor("fogBlue") static void honeydusk$blue(float blue) { throw new AssertionError(); }
}
