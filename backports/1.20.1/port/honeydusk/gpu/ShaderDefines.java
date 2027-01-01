package honeydusk.gpu;

import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;

// the #defines a pipeline puts at the top of its shaders
public record ShaderDefines(Map<String, String> values, Set<String> flags) {
    public static final ShaderDefines EMPTY = new ShaderDefines(Map.of(), Set.of());

    public static Builder builder() { return new Builder(); }

    public boolean isEmpty() { return values.isEmpty() && flags.isEmpty(); }

    public String asSourceDirectives() {
        var out = new StringBuilder();
        values.forEach((name, value) -> out.append("#define ").append(name).append(' ').append(value).append('\n'));
        flags.forEach(flag -> out.append("#define ").append(flag).append('\n'));
        return out.toString();
    }

    public ShaderDefines withOverrides(ShaderDefines more) {
        if (isEmpty()) return more;
        if (more.isEmpty()) return this;
        var builder = builder();
        builder.values.putAll(values);
        builder.values.putAll(more.values);
        builder.flags.addAll(flags);
        builder.flags.addAll(more.flags);
        return builder.build();
    }

    public static final class Builder {
        final Map<String, String> values = new LinkedHashMap<>();
        final Set<String> flags = new LinkedHashSet<>();

        public Builder define(String flag) { flags.add(flag); return this; }

        public Builder define(String name, int value) { values.put(name, String.valueOf(value)); return this; }

        public Builder define(String name, float value) {
            String text = String.valueOf(value);
            values.put(name, text.contains(".") || text.contains("E") ? text : text + ".0");
            return this;
        }

        public ShaderDefines build() { return new ShaderDefines(Map.copyOf(values), Set.copyOf(flags)); }
    }
}
