package honeydusk.mixin;

import com.mojang.blaze3d.systems.RenderSystem;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(value = RenderSystem.class, remap = false)
public interface RenderSystemInvoker {
    @Invoker("pollEvents") static void honeydusk$pollEvents() { throw new AssertionError(); }
}
