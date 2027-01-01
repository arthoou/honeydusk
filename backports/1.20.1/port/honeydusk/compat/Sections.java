package honeydusk.compat;

import honeydusk.mixin.CompiledSectionAccess;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.chunk.SectionRenderDispatcher;
import net.minecraft.core.SectionPos;

// what a section of 1.21.5 and later answers that the sections of 1.21.1 keep in other places
public final class Sections {
    private Sections() {}

    // the section's place packed as SectionPos.asLong
    public static long node(SectionRenderDispatcher.RenderSection section) {
        var origin = section.getOrigin();
        return SectionPos.asLong(origin.getX() >> 4, origin.getY() >> 4, origin.getZ() >> 4);
    }

    // how the translucent faces were put in order when the mesh was made
    public static Object sortState(SectionRenderDispatcher.CompiledSection compiled) { return ((CompiledSectionAccess) compiled).honeydusk$sortState(); }

    public static boolean resortScheduled(SectionRenderDispatcher.RenderSection section) {
        return ((honeydusk.compat.CompiledSectionFacts) section.getCompiled()).honeydusk$sorting();
    }

    public static boolean resort(SectionRenderDispatcher.RenderSection section, SectionRenderDispatcher dispatcher) {
        return section.resortTransparency(RenderType.translucent(), dispatcher);
    }
}
