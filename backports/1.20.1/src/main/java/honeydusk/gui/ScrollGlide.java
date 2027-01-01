package honeydusk.gui;

import honeydusk.Clock;
import honeydusk.HoneyduskOptions;
import java.util.function.DoubleConsumer;

// the wheel sends a list to a place and the list glides there
public final class ScrollGlide {
    private double goal = Double.NaN;
    private boolean gliding;
    private long last;
    // when the list last drew itself, one that draws on its own is left alone
    private long drawn;

    // the place the wheel sends the list to, or false when the list scrolls the game's way
    public boolean wheel(double at, double most, double down, double rate, boolean bar) {
        if (!HoneyduskOptions.smoothScroll() || !bar || Clock.nanos() - drawn > 200_000_000L) return false;
        double from = Double.isNaN(goal) ? at : goal;
        if (Double.isNaN(goal)) last = Clock.nanos();
        goal = Math.max(0.0, Math.min(most, from - down * rate));
        return true;
    }

    public void frame(double at, double most, DoubleConsumer set) {
        long now = Clock.nanos();
        drawn = now;
        if (Double.isNaN(goal)) return;
        double passed = Math.max(0.0, Math.min(0.1, (now - last) / 1.0e9)), to = Math.min(goal, most);
        last = now;
        double next = to + (at - to) * Math.exp(-passed * 15.0);
        boolean there = Math.abs(to - next) < 0.3;
        gliding = true;
        set.accept(there ? to : next);
        gliding = false;
        if (there) goal = Double.NaN;
    }

    // a drag of the bar or a jump to an entry takes over from the glide
    public void moved(double amount, double at) {
        if (!gliding && amount != at) goal = Double.NaN;
    }
}
