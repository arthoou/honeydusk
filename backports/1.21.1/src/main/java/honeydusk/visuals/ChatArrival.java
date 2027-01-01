package honeydusk.visuals;

import honeydusk.HoneyduskOptions;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.mojang.math.Axis;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.util.FormattedCharSequence;

public final class ChatArrival {
    public static final int SLIDE = 1, RISE = 2, POP = 3, TYPED = 4, SWING = 5;
    // how long a line takes to settle, in seconds
    private static final float SETTLE = 0.32f;
    // a typed line shows a letter every so many seconds, within these bounds for the whole line
    private static final float LETTER = 0.02f, TYPED_LEAST = 0.25f, TYPED_MOST = 0.9f;
    private static final int KEPT = 64;
    // when the messages of each recent tick came, by the tick they carry
    private static final int[] TICKS = new int[KEPT];
    private static final long[] WHENS = new long[KEPT];
    private static boolean fresh;
    private static int drawn = Integer.MIN_VALUE;

    private ChatArrival() {}

    public static boolean on() { return HoneyduskOptions.chatArrival(); }

    // a message is new while the chat takes it in, and not when the chat lays its old lines out again
    public static void taking(boolean now) { fresh = now; }

    public static void arrived(int tick) {
        if (!fresh || !on()) return;
        int slot = Math.floorMod(tick, KEPT);
        if (TICKS[slot] == tick && WHENS[slot] != 0L) return;
        TICKS[slot] = tick;
        WHENS[slot] = System.nanoTime();
        if (HoneyduskOptions.chatSound()) honeydusk.gui.Sounds.line();
    }

    public static void line(int addedTick) { drawn = addedTick; }

    private static float age() {
        int slot = Math.floorMod(drawn, KEPT);
        if (TICKS[slot] != drawn || WHENS[slot] == 0L) return Float.MAX_VALUE;
        return (System.nanoTime() - WHENS[slot]) / 1.0e9f;
    }

    public static int draw(GuiGraphics graphics, Font font, FormattedCharSequence message, int x, int y, int color, Operation<Integer> text) {
        // a faster chat is the same motion with its clock running quicker
        float age = on() ? age() * HoneyduskOptions.chatSpeed() : Float.MAX_VALUE;
        int style = HoneyduskOptions.chatStyle();
        if (style == TYPED) {
            int letters = count(message);
            float whole = Math.max(TYPED_LEAST, Math.min(TYPED_MOST, letters * LETTER));
            if (age < whole) message = cut(message, (int) (letters * age / whole));
            return text.call(graphics, font, message, x, y, color);
        }
        if (age >= SETTLE) return text.call(graphics, font, message, x, y, color);
        float left = 1.0f - age / SETTLE, eased = 1.0f - left * left * left, away = 1.0f - eased;
        // the font takes an alpha under 4 as opaque, so a line that faint is not drawn yet
        int alpha = (int) ((color >>> 24) * eased);
        if (alpha < 4) return 0;
        // the middle of the line's height, which a pop and a swing turn about
        float middle = y + 4.5f;
        var pose = graphics.pose();
        pose.pushPose();
        switch (style) {
            case RISE -> pose.translate(0.0f, away * 7.0f, 0.0f);
            case POP -> {
                pose.translate(0.0f, middle, 0.0f);
                pose.scale(1.0f + 0.2f * away, 1.0f + 0.2f * away, 1.0f);
                pose.translate(0.0f, -middle, 0.0f);
            }
            case SWING -> {
                pose.translate(0.0f, middle, 0.0f);
                pose.mulPose(Axis.ZP.rotation(-0.1f * away));
                pose.translate(0.0f, -middle, 0.0f);
            }
            default -> pose.translate(-28.0f * away, 0.0f, 0.0f);
        }
        int drawn = text.call(graphics, font, message, x, y, (color & 0xFFFFFF) | alpha << 24);
        pose.popPose();
        return drawn;
    }

    private static int count(FormattedCharSequence message) {
        int[] letters = {0};
        message.accept((position, style, codePoint) -> {
            letters[0]++;
            return true;
        });
        return letters[0];
    }

    private static FormattedCharSequence cut(FormattedCharSequence message, int shown) {
        return sink -> {
            int[] at = {0};
            return message.accept((position, style, codePoint) -> at[0]++ < shown && sink.accept(position, style, codePoint));
        };
    }
}
