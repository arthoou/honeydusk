package honeydusk.budget;

import com.mojang.blaze3d.pipeline.RenderTarget;
import honeydusk.HoneyduskOptions;
import honeydusk.IrisPacks;
import honeydusk.mixin.TargetAccess;
import honeydusk.photo.PhotoMode;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import net.minecraft.client.Minecraft;
import honeydusk.gpu.PostChain;
import net.minecraft.resources.ResourceLocation;

// draws the world on a smaller image and brings it up to the screen's before the hand and the interface
public final class WorldScale {
    public static final ResourceLocation EFFECT = ResourceLocation.fromNamespaceAndPath("honeydusk", "world_scale");
    private static final String WORLD = "honeydusk:world";
    private static final ResourceLocation WORLD_TARGET = ResourceLocation.parse(WORLD);

    private static RenderTarget small;
    private static boolean drawing;
    private static boolean entered = true;

    private WorldScale() {}

    public static String chain() {
        return "{\"targets\":{},\"passes\":[{\"vertex_shader\":\"" + honeydusk.visuals.PostShaders.QUAD + "\",\"fragment_shader\":\"honeydusk:post/upscale\",\"inputs\":["
                + "{\"sampler_name\":\"World\",\"target\":\"" + WORLD + "\",\"bilinear\":true}],\"output\":\"minecraft:main\"}]}";
    }

    // what part of the screen's width and height the world is drawn at
    static float share() {
        if (Meter.running()) return Meter.share();
        if (!HoneyduskOptions.worldScale() || PhotoMode.on()) return 1.0f;
        return HoneyduskOptions.keepFrames() ? Steady.world() : HoneyduskOptions.worldShare();
    }

    // the next frame is the first of a world
    public static void enter() { entered = true; }

    // the game's own effects over the finished picture read its depth at full size, so with one of them the world stays at full size as well.
    // a pack of iris holds on to the depth it finds, and it may look for it in the first frame of a world
    public static void begin(boolean effects) {
        float share = share();
        boolean first = entered;
        entered = false;
        if (share > 0.995f || effects || first || IrisPacks.drawing()) {
            if (small != null && !HoneyduskOptions.worldScale() && !Meter.running()) {
                small.destroyBuffers();
                small = null;
            }
            return;
        }
        var main = Minecraft.getInstance().getMainRenderTarget();
        int width = Math.max(16, Math.round(main.width * share)), height = Math.max(16, Math.round(main.height * share));
        if (small == null) small = WorldImage.make(width, height);
        else if (small.width != width || small.height != height) small.resize(width, height, net.minecraft.client.Minecraft.ON_OSX);
        swap(main, small);
        WorldImage.clear(main);
        drawing = true;
    }

    public static void finish(Object pool) {
        if (!drawing) return;
        drawing = false;
        var main = Minecraft.getInstance().getMainRenderTarget();
        swap(main, small);
        var chain = PostChain.get(EFFECT);
        if (chain == null) return;
        chain.process(Map.of(PostChain.MAIN_TARGET_ID, main, WORLD_TARGET, small), main.width, main.height, null);
    }

    // the two images change places, framebuffer, textures and size, so whatever draws into the main one draws into the other
    private static void swap(RenderTarget one, RenderTarget other) {
        int width = one.width, height = one.height, viewWidth = one.viewWidth, viewHeight = one.viewHeight, frame = one.frameBufferId;
        one.width = other.width;
        one.height = other.height;
        one.viewWidth = other.viewWidth;
        one.viewHeight = other.viewHeight;
        one.frameBufferId = other.frameBufferId;
        other.width = width;
        other.height = height;
        other.viewWidth = viewWidth;
        other.viewHeight = viewHeight;
        other.frameBufferId = frame;
        var first = (TargetAccess) one;
        var second = (TargetAccess) other;
        int color = first.honeydusk$color(), depth = first.honeydusk$depth();
        first.honeydusk$color(second.honeydusk$color());
        first.honeydusk$depth(second.honeydusk$depth());
        second.honeydusk$color(color);
        second.honeydusk$depth(depth);
        one.bindWrite(true);
    }

}
