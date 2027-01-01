package honeydusk.gpu;

public enum ShaderType {
    VERTEX("vertex", ".vsh"), FRAGMENT("fragment", ".fsh");

    private final String name, extension;

    ShaderType(String name, String extension) {
        this.name = name;
        this.extension = extension;
    }

    public String getName() { return name; }

    public String extension() { return extension; }
}
