package honeydusk.compat;

import org.lwjgl.glfw.GLFW;

// the standard pointers, made the first time they are asked for
public final class CursorTypes {
    public static final CursorType ARROW = standard("arrow", GLFW.GLFW_ARROW_CURSOR);
    public static final CursorType IBEAM = standard("ibeam", GLFW.GLFW_IBEAM_CURSOR);
    public static final CursorType CROSSHAIR = standard("crosshair", GLFW.GLFW_CROSSHAIR_CURSOR);
    public static final CursorType POINTING_HAND = standard("pointing_hand", GLFW.GLFW_HAND_CURSOR);
    public static final CursorType RESIZE_NS = standard("resize_ns", GLFW.GLFW_VRESIZE_CURSOR);
    public static final CursorType RESIZE_EW = standard("resize_ew", GLFW.GLFW_HRESIZE_CURSOR);
    public static final CursorType RESIZE_ALL = standard("resize_all", 0x00036009);
    public static final CursorType NOT_ALLOWED = standard("not_allowed", 0x0003600A);

    private CursorTypes() {}

    private static CursorType standard(String name, int shape) {
        return new CursorType(name, -shape);
    }

    // the GLFW handle of a pointer; a standard one is made here on first use (its handle is kept as minus its shape until then)
    static long handle(CursorType type) {
        if (type.handle() >= 0L) return type.handle();
        return STANDARD.computeIfAbsent(type.name(), name -> {
            long made = GLFW.glfwCreateStandardCursor((int) -type.handle());
            return made;
        });
    }

    private static final java.util.Map<String, Long> STANDARD = new java.util.HashMap<>();
}
