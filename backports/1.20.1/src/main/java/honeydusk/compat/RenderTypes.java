package honeydusk.compat;

import java.util.IdentityHashMap;
import java.util.Map;
import java.util.Set;
import net.minecraft.client.renderer.RenderType;

public final class RenderTypes {
    // the materials of creatures and things that draw without blending (a render type of 1.21.1 names itself first in its text)
    private static final Set<String> OPAQUE = Set.of("entity_solid", "entity_solid_z_offset_forward", "entity_cutout", "entity_cutout_no_cull",
            "entity_cutout_no_cull_z_offset", "entity_smooth_cutout", "armor_cutout_no_cull", "item_entity_cutout", "solid", "cutout", "cutout_mipped");
    private static final Map<RenderType, Boolean> KNOWN = new IdentityHashMap<>();

    private RenderTypes() {}

    public static String name(RenderType type) {
        String text = type.toString();
        int open = text.indexOf('['), end = text.indexOf(':', open + 1);
        return open < 0 || end < 0 ? text : text.substring(open + 1, end);
    }

    private static final Map<RenderType, Object> TEXTURES = new IdentityHashMap<>();
    private static final Object NONE = new Object();

    // the picture a render type draws with (1.21.1 tells it in its text as texture[Optional[namespace:path]...), or null
    public static net.minecraft.resources.ResourceLocation texture(RenderType type) {
        Object known = TEXTURES.computeIfAbsent(type, t -> {
            String text = t.toString();
            int at = text.indexOf("texture[Optional[");
            if (at < 0) return NONE;
            int from = at + "texture[Optional[".length(), end = text.indexOf(']', from);
            var parsed = end < 0 ? null : net.minecraft.resources.ResourceLocation.tryParse(text.substring(from, end));
            return parsed == null ? NONE : parsed;
        });
        return known == NONE ? null : (net.minecraft.resources.ResourceLocation) known;
    }

    // whether a render type blends what it draws into what lies under it
    public static boolean blends(RenderType type) {
        return !KNOWN.computeIfAbsent(type, t -> OPAQUE.contains(name(t)));
    }
}
