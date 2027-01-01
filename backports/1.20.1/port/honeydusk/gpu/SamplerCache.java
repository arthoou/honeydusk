package honeydusk.gpu;

import java.util.HashMap;
import java.util.Map;
import java.util.OptionalDouble;

public final class SamplerCache {
    private final Map<String, GpuSampler> samplers = new HashMap<>();

    public GpuSampler getSampler(AddressMode u, AddressMode v, FilterMode minify, FilterMode magnify, boolean mips) {
        String key = u + "/" + v + "/" + minify + "/" + magnify + "/" + mips;
        return samplers.computeIfAbsent(key, k -> new GpuSampler(u, v, minify, magnify, 1, mips ? OptionalDouble.empty() : OptionalDouble.of(0.0)));
    }

    public GpuSampler getClampToEdge(FilterMode filter) { return getClampToEdge(filter, false); }

    public GpuSampler getClampToEdge(FilterMode filter, boolean mips) {
        return getSampler(AddressMode.CLAMP_TO_EDGE, AddressMode.CLAMP_TO_EDGE, filter, filter, mips);
    }

    public GpuSampler getRepeat(FilterMode filter) { return getRepeat(filter, false); }

    public GpuSampler getRepeat(FilterMode filter, boolean mips) { return getSampler(AddressMode.REPEAT, AddressMode.REPEAT, filter, filter, mips); }

    void close() {
        samplers.values().forEach(GpuSampler::close);
        samplers.clear();
    }
}
