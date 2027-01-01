package honeydusk.hud;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.food.FoodProperties;

// what a food gives back: a row of drumsticks for the hunger and a row of honey drops for the saturation
record FoodPeek(FoodProperties food) implements Peek {
    static final ResourceLocation FULL = ResourceLocation.withDefaultNamespace("hud/food_full"), HALF = ResourceLocation.withDefaultNamespace("hud/food_half"),
            EMPTY = ResourceLocation.withDefaultNamespace("hud/food_empty");
    private static final int STEP = 8, MOST = 10;

    // both are told in halves, as the hunger bar is
    private int hunger() { return Math.max(0, food.nutrition()); }

    private int saturation() { return Math.max(0, Math.round(food.saturation())); }

    private static int signs(int halves) { return halves > 2 * MOST ? 1 : (halves + 1) / 2; }

    private static int across(Font font, int halves) { return signs(halves) * STEP + 1 + (halves > 2 * MOST ? font.width(more(halves)) + 2 : 0); }

    private static String more(int halves) { return "x" + (halves + 1) / 2; }

    @Override
    public int getHeight() { return saturation() > 0 ? 21 : 12; }

    @Override
    public int getWidth(Font font) { return Math.max(across(font, hunger()), across(font, saturation())); }

    @Override
    public void renderImage(Font font, int x, int y, GuiGraphics graphics) {
        int hunger = hunger(), saturation = saturation(), count = signs(hunger);
        // a half stands first, as it does at the end of the hunger bar
        for (int at = 0; at < count; at++) {
            honeydusk.compat.Gui.blitSprite(graphics, EMPTY, x + at * STEP, y, 9, 9);
            honeydusk.compat.Gui.blitSprite(graphics, at == 0 && hunger % 2 == 1 ? HALF : FULL, x + at * STEP, y, 9, 9);
        }
        if (hunger > 2 * MOST) graphics.drawString(font, more(hunger), x + STEP + 3, y + 1, Signs.PALE);
        count = signs(saturation);
        for (int at = 0; at < count; at++) {
            Signs.draw(graphics, String.valueOf(at == 0 && saturation % 2 == 1 ? Signs.HALF_DROP : Signs.DROP), x + 1 + at * STEP, y + 11, 0xFFFFFFFF);
        }
        if (saturation > 2 * MOST) graphics.drawString(font, more(saturation), x + STEP + 3, y + 11, Signs.PALE);
    }
}
