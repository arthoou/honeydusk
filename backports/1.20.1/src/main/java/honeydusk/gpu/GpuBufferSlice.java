package honeydusk.gpu;

public record GpuBufferSlice(GpuBuffer buffer, long offset, long length) {
    public GpuBufferSlice slice(long from, long size) {
        if (from < 0 || size < 0 || from + size > length) throw new IllegalArgumentException("slice " + from + "+" + size + " of " + length);
        return new GpuBufferSlice(buffer, offset + from, size);
    }
}
