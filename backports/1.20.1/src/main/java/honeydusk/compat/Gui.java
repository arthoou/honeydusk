package honeydusk.compat;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import honeydusk.gui.Canvas;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.resources.ResourceLocation;

// The textured draws of the menus as 1.21.6 and later call them (a picture tinted by a colour), for the GuiGraphics of
// 1.21.1. On Honeydusk's Canvas they join its batches, elsewhere they are drawn right away, as 1.21.1 draws a picture.
public final class Gui {
    private Gui() {}

    public static void blit(GuiGraphics graphics, ResourceLocation texture, int x, int y, float u, float v, int wide, int tall, int sheetWide, int sheetTall) {
        blit(graphics, texture, x, y, u, v, wide, tall, wide, tall, sheetWide, sheetTall, -1);
    }

    public static void blit(GuiGraphics graphics, ResourceLocation texture, int x, int y, float u, float v, int wide, int tall, int sheetWide, int sheetTall, int color) {
        blit(graphics, texture, x, y, u, v, wide, tall, wide, tall, sheetWide, sheetTall, color);
    }

    public static void blit(GuiGraphics graphics, ResourceLocation texture, int x, int y, float u, float v, int wide, int tall, int across, int down, int sheetWide, int sheetTall) {
        blit(graphics, texture, x, y, u, v, wide, tall, across, down, sheetWide, sheetTall, -1);
    }

    public static void blit(GuiGraphics graphics, ResourceLocation texture, int x, int y, float u, float v, int wide, int tall, int across, int down, int sheetWide, int sheetTall, int color) {
        if (color >>> 24 == 0) return;
        float u0 = u / sheetWide, v0 = v / sheetTall, u1 = (u + across) / sheetWide, v1 = (v + down) / sheetTall;
        if (graphics instanceof Canvas canvas) {
            canvas.picture(texture, x, y, x + wide, y + tall, u0, v0, u1, v1, color);
            return;
        }
        draw(graphics, texture, x, y, x + wide, y + tall, u0, v0, u1, v1, color);
    }

    public static void draw(GuiGraphics graphics, ResourceLocation texture, float x0, float y0, float x1, float y1, float u0, float v0, float u1, float v1, int color) {
        RenderSystem.setShaderTexture(0, texture);
        RenderSystem.setShader(GameRenderer::getPositionTexColorShader);
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        var pose = graphics.pose().last().pose();
        var vertices = Builder.tesselator(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
        vertices.addVertex(pose, x0, y0, 0.0f).setUv(u0, v0).setColor(color);
        vertices.addVertex(pose, x0, y1, 0.0f).setUv(u0, v1).setColor(color);
        vertices.addVertex(pose, x1, y1, 0.0f).setUv(u1, v1).setColor(color);
        vertices.addVertex(pose, x1, y0, 0.0f).setUv(u1, v0).setColor(color);
        vertices.buildOrThrow().draw();
        RenderSystem.disableBlend();
    }

    public static void blitSprite(GuiGraphics graphics, ResourceLocation sprite, int x, int y, int wide, int tall) {
        blitSprite(graphics, sprite, x, y, wide, tall, -1);
    }

    // 1.20.1 has no atlas of menu sprites: the few Honeydusk draws are cut from the sheets they came from
    private record Cut(ResourceLocation sheet, int u, int v, int wide, int tall, int sheetWide, int sheetTall) {}

    private static final ResourceLocation ICONS = new ResourceLocation("textures/gui/icons.png"), CHEST = new ResourceLocation("textures/gui/container/generic_54.png");
    private static final java.util.Map<ResourceLocation, Cut> CUTS = java.util.Map.of(
            new ResourceLocation("hud/food_empty"), new Cut(ICONS, 16, 27, 9, 9, 256, 256),
            new ResourceLocation("hud/food_full"), new Cut(ICONS, 52, 27, 9, 9, 256, 256),
            new ResourceLocation("hud/food_half"), new Cut(ICONS, 61, 27, 9, 9, 256, 256),
            new ResourceLocation("container/slot"), new Cut(CHEST, 7, 17, 18, 18, 256, 256));

    public static void blitSprite(GuiGraphics graphics, ResourceLocation sprite, int x, int y, int wide, int tall, int color) {
        var cut = CUTS.get(sprite);
        if (cut == null) return;
        blit(graphics, cut.sheet(), x, y, cut.u(), cut.v(), wide, tall, cut.wide(), cut.tall(), cut.sheetWide(), cut.sheetTall(), color);
    }
}
