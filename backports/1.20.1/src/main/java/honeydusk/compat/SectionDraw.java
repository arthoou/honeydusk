package honeydusk.compat;

import com.mojang.blaze3d.vertex.VertexFormat;

// how a layer of a section is drawn, as the game tells it from 26.1 on
public record SectionDraw(int indexCount, VertexFormat.IndexType indexType, boolean hasCustomIndexBuffer) {
    // how many layers a section has, known without making the layers
    public static final int LAYERS = 5;
}
