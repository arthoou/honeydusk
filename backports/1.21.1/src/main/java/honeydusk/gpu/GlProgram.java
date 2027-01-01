package honeydusk.gpu;

import com.mojang.blaze3d.vertex.VertexFormat;
import honeydusk.Honeydusk;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.lwjgl.opengl.GL20;
import org.lwjgl.opengl.GL31;
import org.lwjgl.system.MemoryStack;

// the linked shaders of a pipeline, with the place of each of its uniform blocks and samplers
public final class GlProgram {
    final int id;
    // uniform block name -> binding point
    final Map<String, Integer> blocks = new HashMap<>();
    // sampler name -> texture unit
    final Map<String, Integer> samplers = new HashMap<>();
    final String name;

    private GlProgram(int id, String name) {
        this.id = id;
        this.name = name;
    }

    public int id() { return id; }

    public Integer block(String name) { return blocks.get(name); }

    // the program of a pipeline, made the first time it is asked for; null when its shaders do not compile
    static GlProgram of(RenderPipeline pipeline) {
        if (pipeline.program != null || pipeline.failed) return pipeline.program;
        try {
            pipeline.program = compile(pipeline);
        } catch (Exception failure) {
            pipeline.failed = true;
            Honeydusk.LOG.error("Honeydusk could not make the shaders of {}: {}", pipeline, failure.getMessage());
        }
        return pipeline.program;
    }

    private static GlProgram compile(RenderPipeline pipeline) throws Exception {
        String defines = pipeline.getShaderDefines().asSourceDirectives();
        int vertex = stage(GL20.GL_VERTEX_SHADER, withDefines(ShaderSources.shader(pipeline.getVertexShader(), ShaderType.VERTEX), defines), pipeline.getVertexShader().toString());
        int fragment = stage(GL20.GL_FRAGMENT_SHADER, withDefines(ShaderSources.shader(pipeline.getFragmentShader(), ShaderType.FRAGMENT), defines), pipeline.getFragmentShader().toString());
        int id = GL20.glCreateProgram();
        GL20.glAttachShader(id, vertex);
        GL20.glAttachShader(id, fragment);
        VertexFormat format = pipeline.getVertexFormat();
        List<String> names = format.getElementAttributeNames();
        for (int at = 0; at < names.size(); at++) GL20.glBindAttribLocation(id, at, names.get(at));
        GL20.glLinkProgram(id);
        GL20.glDetachShader(id, vertex);
        GL20.glDetachShader(id, fragment);
        GL20.glDeleteShader(vertex);
        GL20.glDeleteShader(fragment);
        if (GL20.glGetProgrami(id, GL20.GL_LINK_STATUS) == 0) {
            String log = GL20.glGetProgramInfoLog(id);
            GL20.glDeleteProgram(id);
            throw new IllegalStateException("linking " + pipeline + ": " + log.strip());
        }
        var program = new GlProgram(id, pipeline.toString());
        int count = GL20.glGetProgrami(id, GL31.GL_ACTIVE_UNIFORM_BLOCKS);
        for (int block = 0; block < count; block++) {
            String name = GL31.glGetActiveUniformBlockName(id, block);
            int binding = Gpu.blockBinding(name);
            GL31.glUniformBlockBinding(id, block, binding);
            program.blocks.put(name, binding);
        }
        int previous = org.lwjgl.opengl.GL11.glGetInteger(GL20.GL_CURRENT_PROGRAM);
        GL20.glUseProgram(id);
        int unit = 0;
        for (String sampler : pipeline.getSamplers()) {
            int place = GL20.glGetUniformLocation(id, sampler);
            if (place < 0) continue;
            GL20.glUniform1i(place, unit);
            program.samplers.put(sampler, unit++);
        }
        // samplers the shaders read that the pipeline did not name (the game's own pieces), in the order they come
        int uniforms = GL20.glGetProgrami(id, GL20.GL_ACTIVE_UNIFORMS);
        try (MemoryStack stack = MemoryStack.stackPush()) {
            var size = stack.mallocInt(1);
            var type = stack.mallocInt(1);
            for (int each = 0; each < uniforms; each++) {
                String name = GL20.glGetActiveUniform(id, each, size, type);
                if (!isSampler(type.get(0)) || program.samplers.containsKey(name)) continue;
                GL20.glUniform1i(GL20.glGetUniformLocation(id, name), unit);
                program.samplers.put(name, unit++);
            }
        }
        GL20.glUseProgram(previous);
        Gpu.label(org.lwjgl.opengl.KHRDebug.GL_PROGRAM, id, pipeline::toString);
        return program;
    }

    private static boolean isSampler(int type) {
        return type == GL20.GL_SAMPLER_2D || type == 0x8B62 /* shadow */ || type == 0x8DCA /* isampler2D */ || type == 0x8DD2 /* usampler2D */
                || type == GL20.GL_SAMPLER_CUBE || type == 0x8DC2 /* sampler buffer */ || type == 0x8DD0 /* isampler buffer */ || type == 0x8DD8 /* usampler buffer */;
    }

    private static String withDefines(String source, String defines) {
        if (defines.isEmpty()) return source;
        // the defines go right after the #version line
        int line = source.indexOf("#version");
        if (line < 0) return defines + source;
        int end = source.indexOf('\n', line);
        return source.substring(0, end + 1) + defines + source.substring(end + 1);
    }

    private static int stage(int type, String source, String name) {
        int shader = GL20.glCreateShader(type);
        GL20.glShaderSource(shader, source);
        GL20.glCompileShader(shader);
        if (GL20.glGetShaderi(shader, GL20.GL_COMPILE_STATUS) == 0) {
            String log = GL20.glGetShaderInfoLog(shader);
            GL20.glDeleteShader(shader);
            throw new IllegalStateException("compiling " + name + ": " + log.strip());
        }
        return shader;
    }

    void close() { GL20.glDeleteProgram(id); }
}
