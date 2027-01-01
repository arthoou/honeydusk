package honeydusk.gpu;

import java.util.OptionalDouble;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL12;
import org.lwjgl.opengl.GL14;
import org.lwjgl.opengl.GL33;

// how a texture is read; a sampler object of OpenGL 3.3, so the texture's own settings stay as the game left them
public final class GpuSampler implements AutoCloseable {
    final int id;
    private final AddressMode u, v;
    private final FilterMode minify, magnify;
    private final int anisotropy;
    private final OptionalDouble maxLod;

    GpuSampler(AddressMode u, AddressMode v, FilterMode minify, FilterMode magnify, int anisotropy, OptionalDouble maxLod) {
        this.u = u;
        this.v = v;
        this.minify = minify;
        this.magnify = magnify;
        this.anisotropy = anisotropy;
        this.maxLod = maxLod;
        id = GL33.glGenSamplers();
        GL33.glSamplerParameteri(id, GL11.GL_TEXTURE_WRAP_S, wrap(u));
        GL33.glSamplerParameteri(id, GL11.GL_TEXTURE_WRAP_T, wrap(v));
        boolean mips = maxLod.isEmpty() || maxLod.getAsDouble() > 0.0;
        int min = minify == FilterMode.LINEAR ? (mips ? GL11.GL_LINEAR_MIPMAP_LINEAR : GL11.GL_LINEAR) : (mips ? GL11.GL_NEAREST_MIPMAP_LINEAR : GL11.GL_NEAREST);
        GL33.glSamplerParameteri(id, GL11.GL_TEXTURE_MIN_FILTER, min);
        GL33.glSamplerParameteri(id, GL11.GL_TEXTURE_MAG_FILTER, magnify == FilterMode.LINEAR ? GL11.GL_LINEAR : GL11.GL_NEAREST);
        if (maxLod.isPresent()) GL33.glSamplerParameterf(id, GL12.GL_TEXTURE_MAX_LOD, (float) maxLod.getAsDouble());
        if (anisotropy > 1 && Gpu.caps().anisotropy) GL33.glSamplerParameterf(id, 0x84FE, anisotropy);
    }

    private static int wrap(AddressMode mode) { return mode == AddressMode.REPEAT ? GL11.GL_REPEAT : GL12.GL_CLAMP_TO_EDGE; }

    public AddressMode getAddressModeU() { return u; }

    public AddressMode getAddressModeV() { return v; }

    public FilterMode getMinFilter() { return minify; }

    public FilterMode getMagFilter() { return magnify; }

    public int getMaxAnisotropy() { return anisotropy; }

    public OptionalDouble getMaxLod() { return maxLod; }

    @Override public void close() { GL33.glDeleteSamplers(id); }

    static int unused() { return GL14.GL_FUNC_ADD; }
}
