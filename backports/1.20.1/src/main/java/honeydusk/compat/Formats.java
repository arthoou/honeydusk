package honeydusk.compat;

import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.blaze3d.vertex.VertexFormatElement;

// where a part lies in a vertex, as 1.21's VertexFormat.getOffset tells. 1.20.1 lists the parts, padding among them, and
// keeps their places to itself
public final class Formats {
    private Formats() {}

    public static int offset(VertexFormat format, VertexFormatElement element) {
        int at = 0;
        for (var each : format.getElements()) {
            if (each.equals(element)) return at;
            at += each.getByteSize();
        }
        return -1;
    }

    public static int offsetAt(VertexFormat format, int index) {
        int at = 0;
        var elements = format.getElements();
        for (int each = 0; each < index; each++) at += elements.get(each).getByteSize();
        return at;
    }
}
