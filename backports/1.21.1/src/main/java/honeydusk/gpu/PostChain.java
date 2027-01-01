package honeydusk.gpu;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import honeydusk.Honeydusk;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.OptionalInt;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import org.lwjgl.system.MemoryUtil;

// A chain of full-screen passes, read from the post effect format of 1.21.5 and later (targets, then passes with their
// shaders, inputs, output and uniform blocks), run through honeydusk.gpu. Each pass reads its inputs as <name>Sampler and
// the sizes of its output and inputs in the block SamplerInfo, as it does there.
public final class PostChain implements honeydusk.visuals.PostShaders.Chain {
    public static final ResourceLocation MAIN_TARGET_ID = ResourceLocation.withDefaultNamespace("main");
    private static final Map<ResourceLocation, String> SOURCES = new ConcurrentHashMap<>();
    private static final Map<ResourceLocation, PostChain> MADE = new HashMap<>();

    private record TargetSpec(Integer width, Integer height, boolean persistent) {}

    private record Input(String sampler, ResourceLocation target, boolean depth, ResourceLocation location, int width, int height, boolean bilinear) {}

    // a pass's own uniform blocks, by name, and whether a block is still the one it was made with
    public final class Pass implements honeydusk.visuals.PostShaders.Pass, PostPass {
        final RenderPipeline pipeline;
        final List<Input> inputs;
        final ResourceLocation output;
        final Map<String, GpuBuffer> uniforms = new LinkedHashMap<>();
        final ResourceLocation fragment;

        Pass(RenderPipeline pipeline, List<Input> inputs, ResourceLocation output, ResourceLocation fragment) {
            this.pipeline = pipeline;
            this.inputs = inputs;
            this.output = output;
            this.fragment = fragment;
        }

        @Override public Map<String, GpuBuffer> honeydusk$uniforms() { return uniforms; }

        public ResourceLocation fragmentShaderId() { return fragment; }
    }

    // an image a chain draws into between its passes
    public static final class Target {
        final GlTexture color;
        final GpuTextureView view;

        Target(int width, int height, String label) {
            color = (GlTexture) Gpu.device().createTexture(label, GpuTexture.USAGE_RENDER_ATTACHMENT | GpuTexture.USAGE_TEXTURE_BINDING | GpuTexture.USAGE_COPY_DST
                    | GpuTexture.USAGE_COPY_SRC, TextureFormat.RGBA8, width, height, 1, 1);
            view = Gpu.device().createTextureView(color);
        }

        public GpuTexture texture() { return color; }

        public GpuTextureView view() { return view; }

        public int width() { return color.getWidth(0); }

        public int height() { return color.getHeight(0); }

        void close() {
            view.close();
            color.close();
        }
    }

    private final ResourceLocation id;
    private final Map<ResourceLocation, TargetSpec> specs = new LinkedHashMap<>();
    private final List<Pass> passes = new ArrayList<>();
    private final Map<ResourceLocation, Target> targets = new HashMap<>();

    private PostChain(ResourceLocation id) { this.id = id; }

    // the text of a chain Honeydusk made, under its name (honeydusk:post_effect/visuals.json stands for honeydusk:visuals)
    public static void register(ResourceLocation file, String json) {
        String path = file.getPath();
        if (path.startsWith("post_effect/")) path = path.substring("post_effect/".length());
        if (path.endsWith(".json")) path = path.substring(0, path.length() - 5);
        SOURCES.put(ResourceLocation.fromNamespaceAndPath(file.getNamespace(), path), json);
        var old = MADE.remove(ResourceLocation.fromNamespaceAndPath(file.getNamespace(), path));
        if (old != null) old.close();
    }

    // all chains are made anew (after the resources were loaded again)
    public static void forgetAll() {
        // get() also caches misses. Only successfully built chains own GPU resources.
        for (var chain : MADE.values()) if (chain != null) chain.close();
        MADE.clear();
    }

    public static PostChain get(ResourceLocation id) {
        var known = MADE.get(id);
        if (known != null || MADE.containsKey(id)) return known;
        String json = SOURCES.get(id);
        PostChain made = null;
        if (json != null) {
            try {
                made = parse(id, JsonParser.parseString(json).getAsJsonObject());
            } catch (RuntimeException failure) {
                Honeydusk.LOG.error("Honeydusk could not read the post effect {}: {}", id, failure.toString());
            }
        }
        MADE.put(id, made);
        return made;
    }

    private static ResourceLocation name(String text) { return text.contains(":") ? ResourceLocation.parse(text) : ResourceLocation.withDefaultNamespace(text); }

    private static PostChain parse(ResourceLocation id, JsonObject json) {
        var chain = new PostChain(id);
        if (json.has("targets")) {
            for (var entry : json.getAsJsonObject("targets").entrySet()) {
                var target = entry.getValue().getAsJsonObject();
                chain.specs.put(name(entry.getKey()), new TargetSpec(target.has("width") ? target.get("width").getAsInt() : null,
                        target.has("height") ? target.get("height").getAsInt() : null, target.has("persistent") && target.get("persistent").getAsBoolean()));
            }
        }
        for (JsonElement each : json.getAsJsonArray("passes")) {
            var pass = each.getAsJsonObject();
            var vertex = name(pass.get("vertex_shader").getAsString());
            var fragment = name(pass.get("fragment_shader").getAsString());
            var inputs = new ArrayList<Input>();
            var builder = RenderPipeline.builder().withLocation(ResourceLocation.fromNamespaceAndPath(id.getNamespace(), "post/" + id.getPath() + "/" + chain.passes.size()))
                    .withVertexShader(vertex).withFragmentShader(fragment).withVertexFormat(honeydusk.gpu.Gpu.EMPTY_FORMAT, VertexFormat.Mode.TRIANGLES)
                    .withDepthTestFunction(DepthTestFunction.NO_DEPTH_TEST).withDepthWrite(false).withCull(false)
                    .withUniform("SamplerInfo", UniformType.UNIFORM_BUFFER);
            if (pass.has("inputs")) {
                for (JsonElement in : pass.getAsJsonArray("inputs")) {
                    var input = in.getAsJsonObject();
                    String sampler = input.get("sampler_name").getAsString();
                    boolean bilinear = input.has("bilinear") && input.get("bilinear").getAsBoolean();
                    if (input.has("location")) {
                        // Post effects use logical texture IDs. 1.21.1 registers the full texture path.
                        var image = name(input.get("location").getAsString()).withPath(path -> "textures/effect/" + path + ".png");
                        inputs.add(new Input(sampler, null, false, image, input.get("width").getAsInt(), input.get("height").getAsInt(), bilinear));
                    } else {
                        inputs.add(new Input(sampler, name(input.get("target").getAsString()), input.has("use_depth_buffer") && input.get("use_depth_buffer").getAsBoolean(),
                                null, 0, 0, bilinear));
                    }
                    builder.withSampler(sampler + "Sampler");
                }
            }
            var blocks = new LinkedHashMap<String, GpuBuffer>();
            if (pass.has("uniforms")) {
                for (var block : pass.getAsJsonObject("uniforms").entrySet()) {
                    builder.withUniform(block.getKey(), UniformType.UNIFORM_BUFFER);
                    blocks.put(block.getKey(), block(block.getKey(), block.getValue().getAsJsonArray()));
                }
            }
            // a pass that lays its colour over the image multiplies it in (honeydusk.visuals.PostShaders.multiplied)
            if (honeydusk.visuals.PostShaders.multiplied(fragment)) builder.withBlend(honeydusk.render.Draw.multiplying());
            var made = chain.new Pass(builder.build(), inputs, name(pass.get("output").getAsString()), fragment);
            made.uniforms.putAll(blocks);
            chain.passes.add(made);
        }
        return chain;
    }

    // a uniform block of fixed values, written once
    private static GpuBuffer block(String name, com.google.gson.JsonArray values) {
        ByteBuffer data = MemoryUtil.memAlloc(Math.max(16, values.size() * 64));
        try {
            var std = Std140Builder.intoBuffer(data);
            for (JsonElement each : values) {
                var value = each.getAsJsonObject();
                String type = value.get("type").getAsString();
                var raw = value.get("value");
                float[] v;
                if (raw.isJsonArray()) {
                    var list = raw.getAsJsonArray();
                    v = new float[list.size()];
                    for (int at = 0; at < v.length; at++) v[at] = list.get(at).getAsFloat();
                } else v = new float[] {raw.getAsFloat()};
                switch (type) {
                    case "float" -> std.putFloat(v[0]);
                    case "int" -> std.putInt((int) v[0]);
                    case "vec2" -> std.putVec2(v[0], v[1]);
                    case "vec3" -> std.putVec3(v[0], v[1], v[2]);
                    case "vec4" -> std.putVec4(v[0], v[1], v[2], v[3]);
                    case "ivec2" -> std.putIVec2((int) v[0], (int) v[1]);
                    case "ivec3" -> std.putIVec3((int) v[0], (int) v[1], (int) v[2]);
                    case "ivec4" -> std.putIVec4((int) v[0], (int) v[1], (int) v[2], (int) v[3]);
                    case "matrix4x4" -> std.putMat4f(new org.joml.Matrix4f().set(v));
                    default -> throw new IllegalArgumentException("uniform type " + type + " in " + name);
                }
            }
            std.align(16);
            var written = std.get();
            return Gpu.device().createBuffer(() -> "Honeydusk post block " + name, GpuBuffer.USAGE_UNIFORM | GpuBuffer.USAGE_COPY_DST, written);
        } finally {
            MemoryUtil.memFree(data);
        }
    }

    @Override
    public List<PostPass> honeydusk$passes() {
        return (List<PostPass>) (List<?>) passes;
    }

    // the size a target of the chain has, as large as the frame rate allows for the chains over the world
    private int size(Integer own, int screen) {
        if (own == null) return screen;
        float share = honeydusk.budget.Steady.size();
        return share < 1.0f && honeydusk.visuals.PostShaders.world(id) ? Math.max(16, Math.round(own * share)) : own;
    }

    private Target target(ResourceLocation name, int screenWidth, int screenHeight) {
        var spec = specs.get(name);
        int width = size(spec == null ? null : spec.width(), screenWidth), height = size(spec == null ? null : spec.height(), screenHeight);
        var known = targets.get(name);
        if (known == null || known.width() != width || known.height() != height) {
            if (known != null) known.close();
            known = new Target(width, height, "Honeydusk " + id + " " + name);
            targets.put(name, known);
        }
        return known;
    }

    public void process(RenderTarget main, Object unused) { process(Map.of(MAIN_TARGET_ID, main), main.width, main.height, null); }

    // runs the passes in order; the targets named outside the chain (the game's own images) are taken from the map
    public void process(Map<ResourceLocation, RenderTarget> outside, int width, int height, Consumer<String> eachPass) {
        var dynamic = Gpu.dynamicUniforms();
        var encoder = Gpu.device().createCommandEncoder();
        // the scene copy is taken once, before the passes, from the image as the world left it
        for (var name : specs.keySet()) {
            if (honeydusk.visuals.PostShaders.sceneCopy(name)) honeydusk.visuals.PostShaders.copyScene(outside.get(MAIN_TARGET_ID), target(name, width, height));
        }
        int index = 0;
        for (var pass : passes) {
            GpuTextureView out;
            int outWidth, outHeight;
            var game = outside.get(pass.output);
            if (game != null) {
                out = Gpu.color(game);
                outWidth = game.width;
                outHeight = game.height;
            } else {
                var own = target(pass.output, width, height);
                out = own.view;
                outWidth = own.width();
                outHeight = own.height();
            }
            try (var draw = encoder.createRenderPass(() -> "Honeydusk post " + pass.fragment, out, OptionalInt.empty())) {
                draw.setPipeline(pass.pipeline);
                var info = ByteBuffer.allocateDirect(16 + pass.inputs.size() * 8 + 16).order(ByteOrder.nativeOrder());
                var std = Std140Builder.intoBuffer(info).putVec2(outWidth, outHeight);
                for (var input : pass.inputs) {
                    GpuTextureView view;
                    int w, h;
                    if (input.location() != null) {
                        var texture = Minecraft.getInstance().getTextureManager().getTexture(input.location());
                        view = Gpu.texture(texture.getId());
                        w = input.width();
                        h = input.height();
                    } else {
                        var gameTarget = outside.get(input.target());
                        if (gameTarget != null) {
                            view = input.depth() ? Gpu.depth(gameTarget) : Gpu.color(gameTarget);
                            w = gameTarget.width;
                            h = gameTarget.height;
                        } else {
                            var own = target(input.target(), width, height);
                            view = own.view;
                            w = own.width();
                            h = own.height();
                        }
                    }
                    std.putVec2(w, h);
                    draw.bindTexture(input.sampler() + "Sampler", view, Gpu.samplers().getClampToEdge(input.bilinear() ? FilterMode.LINEAR : FilterMode.NEAREST));
                }
                std.align(16);
                draw.setUniform("SamplerInfo", dynamic.write(std.get()));
                for (var block : pass.uniforms.entrySet()) draw.setUniform(block.getKey(), block.getValue());
                draw.draw(0, 3);
            }
            // told after each pass, by the chain's name and the pass's place in it
            if (eachPass != null) eachPass.accept(id + "/" + index);
            index++;
        }
    }

    public void close() {
        targets.values().forEach(Target::close);
        targets.clear();
        for (var pass : passes) for (var buffer : pass.uniforms.values()) if (!honeydusk.visuals.PostShaders.shared(buffer)) buffer.close();
    }
}
