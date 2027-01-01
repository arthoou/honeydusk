package honeydusk.gpu;

public final class GlTextureView extends GpuTextureView {
    private boolean closed;

    GlTextureView(GlTexture texture, int baseMipLevel, int mipLevels) {
        super(texture, baseMipLevel, mipLevels);
    }

    // a view of a texture of the game, made when it is first asked for and kept while the id and size stay the same
    public static GlTextureView of(int id, String label, TextureFormat format, int width, int height) {
        return Gpu.wrapped(id, label, format, width, height);
    }

    public GlTexture gl() { return (GlTexture) texture(); }

    @Override public boolean isClosed() { return closed || texture().isClosed(); }

    @Override public void close() { closed = true; }
}
