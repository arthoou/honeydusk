package honeydusk.gpu;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BinaryOperator;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;

// Where the shaders of honeydusk.gpu come from. A shader named minecraft:... is first looked for among Honeydusk's own
// sources of the same name (assets/honeydusk/shaders/compat), written for this layer in the shape of the game's shaders
// from 1.21.5 on; texts made in code are registered here; every text passes the patches Honeydusk lays over the game's
// shaders; #moj_import pieces are written in as they are read.
public final class ShaderSources {
    private static final Pattern IMPORT = Pattern.compile("^\\s*#moj_import\\s*(?:<([^>]+)>|\"([^\"]+)\")\\s*$", Pattern.MULTILINE);
    private static final Pattern VERSION = Pattern.compile("^\\s*#version[^\\n]*\\n", Pattern.MULTILINE);
    private static final Map<String, String> MADE = new ConcurrentHashMap<>();
    // (name, text) -> text, in the order Honeydusk laid them over the game's shader manager
    private static volatile BinaryOperator<String> patch = (name, text) -> text;

    private ShaderSources() {}

    public static void patches(BinaryOperator<String> patches) { patch = patches; }

    // a text made in code, under the file name it stands for (e.g. honeydusk:shaders/post/bloom.fsh)
    public static void register(ResourceLocation file, String source) { MADE.put(file.toString(), source); }

    public static void forget() { MADE.clear(); }

    public static String shader(ResourceLocation shader, ShaderType type) throws IOException {
        var file = ResourceLocation.fromNamespaceAndPath(shader.getNamespace(), "shaders/" + shader.getPath() + type.extension());
        String text = read(file);
        // the name the game's shader manager would have given it, which the patches look at
        String name = shader + "/" + type.getName();
        text = patch.apply(name, expand(text, new HashSet<>()));
        return text;
    }

    private static String expand(String text, Set<String> seen) throws IOException {
        var out = new StringBuilder();
        Matcher matcher = IMPORT.matcher(text);
        int last = 0;
        while (matcher.find()) {
            out.append(text, last, matcher.start());
            String name = matcher.group(1) != null ? matcher.group(1) : matcher.group(2);
            var piece = name.contains(":") ? ResourceLocation.parse(name) : ResourceLocation.withDefaultNamespace(name);
            var file = ResourceLocation.fromNamespaceAndPath(piece.getNamespace(), "shaders/include/" + piece.getPath());
            if (seen.add(file.toString())) {
                // a piece's own #version line would stand in the middle of the text
                out.append(VERSION.matcher(expand(read(file), seen)).replaceAll(""));
            }
            last = matcher.end();
        }
        out.append(text.substring(last));
        return out.toString();
    }

    public static String read(ResourceLocation file) throws IOException {
        String made = MADE.get(file.toString());
        if (made != null) return made;
        if (file.getNamespace().equals("minecraft")) {
            var own = ResourceLocation.fromNamespaceAndPath("honeydusk", "shaders/compat/" + file.getPath().substring("shaders/".length()));
            String text = resource(own);
            if (text != null) return text;
        }
        String text = resource(file);
        if (text == null) throw new IOException("no shader source " + file);
        return text;
    }

    private static String resource(ResourceLocation file) throws IOException {
        var found = Minecraft.getInstance().getResourceManager().getResource(file);
        if (found.isEmpty()) {
            // before the resources are loaded the mod's own files still are on the class path
            try (InputStream in = ShaderSources.class.getResourceAsStream("/assets/" + file.getNamespace() + "/" + file.getPath())) {
                return in == null ? null : new String(in.readAllBytes(), StandardCharsets.UTF_8);
            }
        }
        try (InputStream in = found.get().open()) {
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }
}
