package honeydusk;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public final class HoneyduskScreen extends Screen {
    private final Screen parent;
    private static final String[] NAMES = {"Speed", "Balanced", "Pretty", "Cinema"};
    public HoneyduskScreen(Screen parent) { super(Component.literal("Honeydusk")); this.parent = parent; }
    @Override protected void init() {
        int x = width / 2 - 100, y = height / 4;
        addRenderableWidget(Button.builder(Component.literal(NAMES[Settings.preset]), b -> {
            Settings.apply(Settings.preset + 1); Settings.save(); b.setMessage(Component.literal(NAMES[Settings.preset]));
            rebuildWidgets();
        }).bounds(x, y, 200, 20).build());
        toggle(x, y + 24, "Sun glow", Settings.halo, () -> Settings.halo = !Settings.halo);
        toggle(x, y + 48, "Cloud layers", Settings.clouds, () -> Settings.clouds = !Settings.clouds);
        toggle(x, y + 72, "Cloud shading", Settings.shading, () -> Settings.shading = !Settings.shading);
        addRenderableWidget(Button.builder(Component.translatable("gui.done"), b -> onClose())
                .bounds(x, y + 108, 200, 20).build());
    }
    private void toggle(int x, int y, String name, boolean on, Runnable action) {
        addRenderableWidget(Button.builder(Component.literal(name + (on ? " ON" : " OFF")), b -> {
            action.run(); Settings.save(); rebuildWidgets();
        }).bounds(x, y, 200, 20).build());
    }
    @Override public void render(GuiGraphics g, int x, int y, float tick) {
        renderBackground(g);
        g.drawCenteredString(font, title, width / 2, height / 4 - 24, 0xffffff);
        super.render(g, x, y, tick);
    }
    @Override public void onClose() { minecraft.setScreen(parent); }
}
