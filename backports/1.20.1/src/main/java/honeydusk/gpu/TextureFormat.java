package honeydusk.gpu;

import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL30;

public enum TextureFormat {
    RGBA8(4, GL11.GL_RGBA8, GL11.GL_RGBA, GL11.GL_UNSIGNED_BYTE),
    RED8(1, GL30.GL_R8, GL11.GL_RED, GL11.GL_UNSIGNED_BYTE),
    RED8I(1, GL30.GL_R8I, GL30.GL_RED_INTEGER, GL11.GL_BYTE),
    DEPTH32(4, GL30.GL_DEPTH_COMPONENT32F, GL11.GL_DEPTH_COMPONENT, GL11.GL_FLOAT);

    private final int pixelSize;
    final int internal, external, type;

    TextureFormat(int pixelSize, int internal, int external, int type) {
        this.pixelSize = pixelSize;
        this.internal = internal;
        this.external = external;
        this.type = type;
    }

    public int pixelSize() { return pixelSize; }

    public boolean hasColorAspect() { return this != DEPTH32; }

    public boolean hasDepthAspect() { return this == DEPTH32; }
}
