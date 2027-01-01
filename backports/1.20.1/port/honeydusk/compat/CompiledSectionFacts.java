package honeydusk.compat;

import net.minecraft.client.renderer.chunk.SectionCompiler;

// what a mesh of 1.21.1 is told of its build, and whether its translucent faces are being put in order again
public interface CompiledSectionFacts {
    void honeydusk$built(SectionCompiler.Results results);

    boolean honeydusk$sorting();

    void honeydusk$sorting(boolean sorting);
}
