package honeydusk;

import net.minecraft.client.Minecraft;
import net.minecraftforge.client.event.InputEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import org.lwjgl.glfw.GLFW;

public final class HoneyduskClient {
    public HoneyduskClient() { Settings.load(); }

    @SubscribeEvent
    public void key(InputEvent.Key event) {
        var mc = Minecraft.getInstance();
        if (event.getKey() == GLFW.GLFW_KEY_K && event.getAction() == GLFW.GLFW_PRESS
                && mc.level != null && mc.screen == null)
            mc.setScreen(new HoneyduskScreen(null));
    }

    @SubscribeEvent
    public void render(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_SKY) return;
        var level = Minecraft.getInstance().level;
        if (level == null || !level.dimensionType().hasSkyLight()) return;
        if (Settings.halo) SkyEffects.sun(event);
        if (Settings.clouds) SkyEffects.clouds(event);
    }
}
