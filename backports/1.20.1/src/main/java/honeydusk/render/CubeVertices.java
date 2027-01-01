package honeydusk.render;

public interface CubeVertices {
    // the bytes one entity vertex takes: place, colour, texture place, overlay, light, normal
    int VERTEX_BYTES = 36;

    long honeydusk$reserve(int vertices);

    // the bytes one block vertex takes: place, colour, texture place, light and, in 1.21.11, a normal
    int BLOCK_VERTEX_BYTES = 32;

    long honeydusk$reserveBlock(int vertices);
}
