package honeydusk.mixin;

import com.mojang.blaze3d.vertex.BufferBuilder;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

// 1.20.1's discard leaves a builder that was never ended still building; 1.21 makes a new builder each time, so one left
// unfinished costs nothing there
@Mixin(BufferBuilder.class)
public interface BufferBuilderAccess {
    @Invoker("reset") void honeydusk$reset();
}
