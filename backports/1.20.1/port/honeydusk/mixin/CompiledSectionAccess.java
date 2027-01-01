package honeydusk.mixin;

import com.mojang.blaze3d.vertex.MeshData;
import net.minecraft.client.renderer.chunk.SectionRenderDispatcher;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(SectionRenderDispatcher.CompiledSection.class)
public interface CompiledSectionAccess {
    @Accessor("transparencyState") MeshData.SortState honeydusk$sortState();

    @Accessor("transparencyState") void honeydusk$sortState(MeshData.SortState state);
}
