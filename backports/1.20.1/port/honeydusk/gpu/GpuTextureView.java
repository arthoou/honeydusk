package honeydusk.gpu;

public abstract class GpuTextureView implements AutoCloseable {
    private final GpuTexture texture;
    private final int baseMipLevel, mipLevels;

    protected GpuTextureView(GpuTexture texture, int baseMipLevel, int mipLevels) {
        this.texture = texture;
        this.baseMipLevel = baseMipLevel;
        this.mipLevels = mipLevels;
    }

    @Override public abstract void close();

    public GpuTexture texture() { return texture; }

    public int baseMipLevel() { return baseMipLevel; }

    public int mipLevels() { return mipLevels; }

    public int getWidth(int mip) { return texture.getWidth(mip + baseMipLevel); }

    public int getHeight(int mip) { return texture.getHeight(mip + baseMipLevel); }

    public abstract boolean isClosed();
}
