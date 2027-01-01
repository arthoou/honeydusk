package honeydusk.render;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.blaze3d.vertex.VertexFormatElement;

public record BlockVertices(int stride, int position, int color, int light) {
    public static BlockVertices of(VertexFormat format) {
        int position = offset(format, DefaultVertexFormat.ELEMENT_POSITION);
        if (position < 0) return null;
        return new BlockVertices(format.getVertexSize(), position,
                offset(format, DefaultVertexFormat.ELEMENT_COLOR),
                offset(format, DefaultVertexFormat.ELEMENT_UV2));
    }

    // 1.20.1's parts are alike when their kind, number and type are: the game's own stand for any of theirs
    private static int offset(VertexFormat format, VertexFormatElement element) { return honeydusk.compat.Formats.offset(format, element); }
}