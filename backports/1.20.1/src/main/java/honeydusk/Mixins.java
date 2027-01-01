package honeydusk;

import java.util.List;
import java.util.Set;
import org.objectweb.asm.tree.ClassNode;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;

// leaves out what works on the game's own sections, faces and creature batches where Sodium has its own
public final class Mixins implements IMixinConfigPlugin {
    private static final Set<String> LAND = Set.of("BakedQuadWriteMixin", "BlocksBesideFabricMixin", "BufferBuilderMixin", "ChunkArrivalMixin", "CompileOrderMixin", "CompiledSectionMeshMixin", "DoorCompileMixin", "EntityCullMixin",
            "FaceShapesMixin", "FarLandMixin", "FluidMurkMixin", "FluidRendererMixin", "FluidRendererNeoForgeMixin", "FluidRendererForgeMixin", "FluidShoreMixin", "IndexedDrawMixin", "LampSectionMixin", "LampSectionNeoForgeMixin", "LampTintMixin", "LandPipelineMixin", "LayerPipelineMixin",
            "LevelRendererMixin", "LightCacheMixin", "MeshOrderMixin", "MeshedBlocksMixin", "MeshedBlocksNeoForgeMixin", "ModelBlockRendererMixin", "ModelBlockRendererNeoForgeMixin", "ModelCubeMixin", "RegionStatesMixin",
            "RenderSectionMarkMixin", "SectionBlocksMixin", "SectionCompilerMixin", "SectionCompilerNeoForgeMixin", "SectionDirtyMixin", "SectionDirtyStateMixin", "SectionFaceMixin", "SectionLookMixin", "SectionOrderMixin",
            "SectionResultsMixin", "SectionSightMixin", "SectionWalkMixin", "SectionWalkNodesMixin", "SectionWalkStateMixin", "SkyUnseenMixin", "SortStateMixin", "SunMapMixin",
            "TerrainClockMixin", "TerrainPipelineMixin", "TerrainSunMixin", "VisibleListMixin", "VisibleSectionsMixin");

    private static final Set<String> NEOFORGE_OWN = Set.of("BlockColorsAccess", "FluidRendererMixin");

    @Override
    public boolean shouldApplyMixin(String target, String mixin) {
        String name = mixin.substring(mixin.lastIndexOf('.') + 1);
        // the forms of methods only NeoForge has
        if (name.endsWith("NeoForgeMixin") && !Platform.NEOFORGE) return false;
        // what NeoForge and Forge have in forms of their own
        if ((Platform.NEOFORGE || Platform.FORGE) && NEOFORGE_OWN.contains(name)) return false;
        if (!Platform.SODIUM) return !name.equals("DoorBesideSodiumMixin") && (Platform.INDIGO || !name.equals("BlocksBesideFabricMixin"));
        return !LAND.contains(name) && !name.startsWith("EntityPace");
    }

    @Override public void onLoad(String mixinPackage) {}

    @Override public String getRefMapperConfig() { return null; }

    @Override public void acceptTargets(Set<String> own, Set<String> others) {}

    @Override public List<String> getMixins() { return null; }

    @Override public void preApply(String target, ClassNode type, String mixin, IMixinInfo info) {}

    @Override public void postApply(String target, ClassNode type, String mixin, IMixinInfo info) {}
}
