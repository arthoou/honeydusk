package honeydusk.gpu;

public abstract class GpuTexture implements AutoCloseable {
    public static final int USAGE_COPY_DST = 1;
    public static final int USAGE_COPY_SRC = 2;
    public static final int USAGE_TEXTURE_BINDING = 4;
    public static final int USAGE_RENDER_ATTACHMENT = 8;
    public static final int USAGE_CUBEMAP_COMPATIBLE = 16;

    private final int usage;
    private final String label;
    private final TextureFormat format;
    private final int width, height, depthOrLayers, mipLevels;

    protected GpuTexture(int usage, String label, TextureFormat format, int width, int height, int depthOrLayers, int mipLevels) {
        this.usage = usage;
        this.label = label;
        this.format = format;
        this.width = width;
        this.height = height;
        this.depthOrLayers = depthOrLayers;
        this.mipLevels = mipLevels;
    }

    public int getWidth(int mip) { return Math.max(1, width >> mip); }

    public int getHeight(int mip) { return Math.max(1, height >> mip); }

    public int getDepthOrLayers() { return depthOrLayers; }

    public int getMipLevels() { return mipLevels; }

    public TextureFormat getFormat() { return format; }

    public int usage() { return usage; }

    public String getLabel() { return label; }

    @Override public abstract void close();

    public abstract boolean isClosed();
}
