package honeydusk.compat;

// a pointer shape as 1.21.9 and later know one: a name and the GLFW cursor it stands for (0 for the system's arrow)
public record CursorType(String name, long handle) {
    public static final CursorType DEFAULT = new CursorType("default", 0L);

    @Override public String toString() { return name; }
}
