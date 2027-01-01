package honeydusk.gui;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import honeydusk.compat.Cursors;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.resources.ResourceLocation;
import org.joml.Matrix4f;

// Batch consecutive parts of the same texture. A texture change, a scissor change or a vanilla
// draw must submit all pending vertices first, preserving the menu's paint order on 1.21.1.
public final class Canvas extends GuiGraphics {
    // how many parts the first batch of the last frame held, which is by far the largest, so the next one rarely has to grow
    private static int roomy = 64;

    private final List<Cut> cuts = new ArrayList<>();
    private final ResourceLocation letters = Type.sheet();
    private Sheet pending;
    private int begun;
    private Cut cut;

    public Canvas(GuiGraphics game, int mouseX, int mouseY) {
        super(Minecraft.getInstance(), game.bufferSource());
        pose().last().pose().set(game.pose().last().pose());
        pose().last().normal().set(game.pose().last().normal());
    }

    // draws what was gathered, so whatever is drawn past the canvas keeps its place between what came before and what comes after
    public void settle() {
        if (pending == null) return;
        if (pending.name.equals(letters) && begun == 1) roomy = Math.max(64, pending.count / 4);
        pending.draw();
        pending = null;
    }

    @Override
    public void fill(int left, int top, int right, int bottom, int color) { fill((float) left, (float) top, (float) right, (float) bottom, color, color); }

    @Override
    public void fillGradient(int left, int top, int right, int bottom, int upper, int lower) { fill((float) left, (float) top, (float) right, (float) bottom, upper, lower); }

    // a fill whose edges may lie between the units
    public void fill(float left, float top, float right, float bottom, int upper, int lower) {
        if ((upper | lower) >>> 24 == 0) return;
        if (letters == null) {
            settle();
            super.fillGradient(Math.round(left), Math.round(top), Math.round(right), Math.round(bottom), upper, lower);
            return;
        }
        float ink = Type.ink();
        part(letters, Math.min(left, right), Math.min(top, bottom), Math.max(left, right), Math.max(top, bottom), ink, 0.5f, ink, 0.5f, upper, lower);
    }

    // a picture, from honeydusk.compat.Gui
    public void picture(ResourceLocation texture, float x0, float y0, float x1, float y1, float u0, float v0, float u1, float v1, int color) {
        part(texture, x0, y0, x1, y1, u0, v0, u1, v1, color, color);
    }

    @Override
    public int drawString(Font font, String text, int x, int y, int color, boolean shadow) {
        // the game's letters go out with its own buffers: what was gathered goes first, and the letters right after it
        settle();
        int end = super.drawString(font, text, x, y, color, shadow);
        flush();
        return end;
    }

    // 1.21.6 lays a menu out in strata; 1.21.1 draws in order, so a stratum only ends what was gathered
    public void nextStratum() { settle(); }

    public void requestCursor(honeydusk.compat.CursorType cursor) { Cursors.request(cursor); }

    @Override
    public void enableScissor(int left, int top, int right, int bottom) {
        settle();
        cuts.add(cut = new Cut(cut, pose().last().pose(), left, top, right, bottom));
        // GuiGraphics in 1.21.1 takes screen coordinates and ignores the pose stack.
        int x = (int) Math.floor(cut.left), y = (int) Math.floor(cut.top);
        super.enableScissor(x, y, Math.max(x, (int) Math.ceil(cut.right)), Math.max(y, (int) Math.ceil(cut.bottom)));
    }

    @Override
    public void disableScissor() {
        settle();
        super.disableScissor();
        cuts.remove(cuts.size() - 1);
        cut = cuts.isEmpty() ? null : cuts.get(cuts.size() - 1);
    }

    private static boolean straight(Matrix4f pose) { return pose.m01() == 0.0f && pose.m10() == 0.0f && pose.m00() > 0.0f && pose.m11() > 0.0f; }

    // what may be drawn on: the box it lies in, and its slanted sides where it was opened on a turned or leaning card
    private static final class Cut {
        float left, top, right, bottom;
        // each side as x, y and distance, what is inside comes out at zero or above
        float[] sides = {};

        Cut(Cut outer, Matrix4f pose, float x0, float y0, float x1, float y1) {
            float[] corner = {x0, y0, x0, y1, x1, y1, x1, y0};
            for (int each = 0; each < 8; each += 2) {
                float x = corner[each], y = corner[each + 1];
                corner[each] = pose.m00() * x + pose.m10() * y + pose.m30();
                corner[each + 1] = pose.m01() * x + pose.m11() * y + pose.m31();
            }
            left = Math.min(Math.min(corner[0], corner[2]), Math.min(corner[4], corner[6]));
            right = Math.max(Math.max(corner[0], corner[2]), Math.max(corner[4], corner[6]));
            top = Math.min(Math.min(corner[1], corner[3]), Math.min(corner[5], corner[7]));
            bottom = Math.max(Math.max(corner[1], corner[3]), Math.max(corner[5], corner[7]));
            if (outer != null) {
                left = Math.max(left, outer.left);
                top = Math.max(top, outer.top);
                right = Math.min(right, outer.right);
                bottom = Math.min(bottom, outer.bottom);
                sides = outer.sides;
            }
            if (straight(pose)) return;
            int first = sides.length;
            sides = Arrays.copyOf(sides, first + 12);
            for (int each = 0; each < 4; each++) {
                float x = corner[each * 2], y = corner[each * 2 + 1], overX = corner[(each * 2 + 2) % 8] - x, overY = corner[(each * 2 + 3) % 8] - y;
                sides[first + each * 3] = overY;
                sides[first + each * 3 + 1] = -overX;
                sides[first + each * 3 + 2] = overX * y - overY * x;
            }
        }
    }

    // a part being cut: the place of each corner, its place on the texture and how far down the part it lies
    private float[] shape = new float[5 * 32], spare = new float[5 * 32];

    private int trim(int corners, float acrossX, float acrossY, float away) {
        int kept = 0;
        float[] next = spare;
        for (int each = 0; each < corners; each++) {
            int at = each * 5, then = (each + 1) % corners * 5;
            float here = shape[at] * acrossX + shape[at + 1] * acrossY + away, there = shape[then] * acrossX + shape[then + 1] * acrossY + away;
            if (here >= 0.0f) System.arraycopy(shape, at, next, kept++ * 5, 5);
            if (here >= 0.0f == there >= 0.0f) continue;
            float share = here / (here - there);
            for (int value = 0; value < 5; value++) next[kept * 5 + value] = shape[at + value] + (shape[then + value] - shape[at + value]) * share;
            kept++;
        }
        spare = shape;
        shape = next;
        return kept;
    }

    private void corner(int which, float x, float y, float u, float v, float down) {
        int at = which * 5;
        shape[at] = x;
        shape[at + 1] = y;
        shape[at + 2] = u;
        shape[at + 3] = v;
        shape[at + 4] = down;
    }

    private void part(ResourceLocation texture, float x0, float y0, float x1, float y1, float u0, float v0, float u1, float v1, int upper, int lower) {
        var pose = pose().last().pose();
        float a = pose.m00(), b = pose.m01(), c = pose.m10(), d = pose.m11(), x = pose.m30(), y = pose.m31();
        if (straight(pose) && (cut == null || cut.sides.length == 0)) {
            float left = a * x0 + x, top = d * y0 + y, right = a * x1 + x, bottom = d * y1 + y;
            if (right <= left || bottom <= top) return;
            if (cut != null) {
                if (left >= cut.right || right <= cut.left || top >= cut.bottom || bottom <= cut.top) return;
                float across = (u1 - u0) / (right - left), down = (v1 - v0) / (bottom - top), tall = bottom - top;
                if (left < cut.left) { u0 += (cut.left - left) * across; left = cut.left; }
                if (right > cut.right) { u1 -= (right - cut.right) * across; right = cut.right; }
                float above = Math.max(0.0f, cut.top - top), below = Math.max(0.0f, bottom - cut.bottom);
                if (above > 0.0f || below > 0.0f) {
                    v0 += above * down;
                    v1 -= below * down;
                    top += above;
                    bottom -= below;
                    if (upper != lower) {
                        int whole = upper;
                        upper = Plate.toward(whole, lower, above / tall);
                        lower = Plate.toward(whole, lower, 1.0f - below / tall);
                    }
                }
            }
            var sheet = sheet(texture);
            sheet.corner(left, top, u0, v0, upper);
            sheet.corner(left, bottom, u0, v1, lower);
            sheet.corner(right, bottom, u1, v1, lower);
            sheet.corner(right, top, u1, v0, upper);
            return;
        }
        corner(0, a * x0 + c * y0 + x, b * x0 + d * y0 + y, u0, v0, 0.0f);
        corner(1, a * x0 + c * y1 + x, b * x0 + d * y1 + y, u0, v1, 1.0f);
        corner(2, a * x1 + c * y1 + x, b * x1 + d * y1 + y, u1, v1, 1.0f);
        corner(3, a * x1 + c * y0 + x, b * x1 + d * y0 + y, u1, v0, 0.0f);
        int corners = 4;
        if (cut != null) {
            corners = trim(corners, 1.0f, 0.0f, -cut.left);
            corners = trim(corners, -1.0f, 0.0f, cut.right);
            corners = trim(corners, 0.0f, 1.0f, -cut.top);
            corners = trim(corners, 0.0f, -1.0f, cut.bottom);
            for (int side = 0; side < cut.sides.length && corners > 0; side += 3) corners = trim(corners, cut.sides[side], cut.sides[side + 1], cut.sides[side + 2]);
        }
        if (corners < 3) return;
        var sheet = sheet(texture);
        // what has more corners than four goes out as a fan of fours, the last of which may close on itself
        for (int first = 1; first + 1 < corners; first += 2) {
            for (int each : new int[] {0, first, first + 1, Math.min(first + 2, corners - 1)}) {
                int at = each * 5;
                sheet.corner(shape[at], shape[at + 1], shape[at + 2], shape[at + 3], upper == lower ? upper : Plate.toward(upper, lower, shape[at + 4]));
            }
        }
    }

    // the batch a part belongs to, told the depth the part is drawn at
    private Sheet sheet(ResourceLocation texture) {
        if (pending == null || !pending.name.equals(texture)) {
            settle();
            int room = texture.equals(letters) ? (begun++ == 0 ? roomy : 64) : 4;
            pending = new Sheet(texture, room);
        }
        pending.depth = pose().last().pose().m32();
        return pending;
    }

    // parts of one texture, four corners each, drawn in the order they were added
    private static final class Sheet {
        final ResourceLocation name;
        float[] places;
        int[] colors;
        int count;

        Sheet(ResourceLocation name, int room) {
            this.name = name;
            places = new float[room * 20];
            colors = new int[room * 4];
        }

        // the depth the menu's pose gives what is drawn now (tooltips and the like lie above the rest)
        float depth;

        void corner(float x, float y, float u, float v, int color) {
            if (count == colors.length) {
                places = Arrays.copyOf(places, places.length * 2);
                colors = Arrays.copyOf(colors, colors.length * 2);
            }
            int at = count * 5;
            places[at] = x;
            places[at + 1] = y;
            places[at + 2] = u;
            places[at + 3] = v;
            places[at + 4] = depth;
            colors[count++] = color;
        }

        // the corners already stand where they are seen, so they go out as they are
        void draw() {
            if (count == 0) return;
            RenderSystem.setShaderTexture(0, name);
            RenderSystem.setShader(GameRenderer::getPositionTexColorShader);
            RenderSystem.enableBlend();
            RenderSystem.defaultBlendFunc();
            BufferBuilder vertices = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
            for (int each = 0, at = 0; each < count; each++, at += 5) vertices.addVertex(places[at], places[at + 1], places[at + 4]).setUv(places[at + 2], places[at + 3]).setColor(colors[each]);
            BufferUploader.drawWithShader(vertices.buildOrThrow());
            RenderSystem.disableBlend();
            count = 0;
        }
    }
}
