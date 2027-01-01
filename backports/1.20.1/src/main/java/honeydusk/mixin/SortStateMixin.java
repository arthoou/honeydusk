package honeydusk.mixin;

import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.VertexFormat;
import honeydusk.render.TranslucentFaces;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;

@Mixin(BufferBuilder.SortState.class)
abstract class SortStateMixin implements TranslucentFaces.Sorted {
    @Shadow @Final VertexFormat.Mode mode;
    @Shadow @Final int vertices;
    @Unique private volatile byte[] honeydusk$facings;
    @Unique private volatile long honeydusk$origin;
    @Unique private volatile int honeydusk$leftOut;

    @Override public byte[] honeydusk$facings() { return honeydusk$facings; }

    @Override public long honeydusk$origin() { return honeydusk$origin; }

    @Override public void honeydusk$facings(byte[] facings, long origin) {
        honeydusk$origin = origin;
        honeydusk$facings = facings;
    }

    @Override public int honeydusk$leftOut() { return honeydusk$leftOut; }

    @Override public void honeydusk$leftOut(int groups) { honeydusk$leftOut = groups; }

    // 1.20.1 picks the size of the indices by how many there are
    @Override public VertexFormat.IndexType honeydusk$indexType() { return VertexFormat.IndexType.least(mode.indexCount(vertices)); }
}
