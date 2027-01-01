package honeydusk.mixin;

import com.mojang.blaze3d.opengl.GlBuffer;
import java.nio.ByteBuffer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(GlBuffer.class)
public interface GlBufferAccess {
    @Accessor("handle") int honeydusk$handle();

    // set when the buffer stays mapped for its whole life (ARB_buffer_storage)
    @Accessor("persistentBuffer") ByteBuffer honeydusk$persistent();
}
