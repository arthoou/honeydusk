package honeydusk.hud;

import honeydusk.gui.Plate;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.level.saveddata.maps.MapId;
import net.minecraft.world.level.saveddata.maps.MapItemSavedData;

// a map drawn in its tooltip on a sheet of paper
record MapPeek(MapId id, MapItemSavedData map) implements Peek {
    private static final int WHOLE = 128, RIM = 5, PAPER = 0xFFE4D2A8, EDGE = 0xFFFFF3DA, LIP = 0xFF9C7A48;

    private static int side() { return Minecraft.getInstance().getWindow().getGuiScaledHeight() < 330 ? 96 : WHOLE; }

    @Override
    public int getHeight() { return side() + 2 * RIM + 6; }

    @Override
    public int getWidth(Font font) { return side() + 2 * RIM; }

    @Override
    public void renderImage(Font font, int x, int y, GuiGraphics graphics) {
        int side = side(), top = y + 1;
        Plate.draw(graphics, x, top, x + side + 2 * RIM, top + side + 2 * RIM, PAPER, EDGE, LIP, 2);
        var pose = graphics.pose();
        pose.pushPose();
        pose.translate(x + RIM, top + RIM, 0.0f);
        pose.scale(side / (float) WHOLE, side / (float) WHOLE, 1.0f);
        // drawn as a map in the hand is, so the marks for the player and for what lies outside show as well
        graphics.flush();
        Minecraft.getInstance().gameRenderer.getMapRenderer().render(pose, graphics.bufferSource(), id, map, false, 0xF000F0);
        graphics.flush();
        pose.popPose();
    }
}
