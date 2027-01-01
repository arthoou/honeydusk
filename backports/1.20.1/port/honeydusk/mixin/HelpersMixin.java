package honeydusk.mixin;

import honeydusk.compat.HelperPlates;

import honeydusk.hud.EffectTimers;
import honeydusk.hud.FoodGhost;
import honeydusk.hud.Helpers;
import honeydusk.hud.LowHealth;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.components.BossHealthOverlay;
import net.minecraft.client.gui.components.ChatComponent;
import net.minecraft.client.gui.components.SubtitleOverlay;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.scores.Objective;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// each part is drawn right after the part of the play screen it belongs to, and is hidden along with it
@Mixin(Gui.class)
abstract class HelpersMixin implements HelperPlates {
    @Shadow @Final private BossHealthOverlay bossOverlay;
    @Shadow @Final private SubtitleOverlay subtitleOverlay;
    @Shadow @Final private ChatComponent chat;
    @Shadow private int tickCount;

    @Inject(require = 0, method = "renderCameraOverlays", at = @At("TAIL"))
    private void honeydusk$hudEdges(GuiGraphics graphics, net.minecraft.client.DeltaTracker delta, CallbackInfo info) { LowHealth.draw(graphics); }

    @Inject(require = 0, method = "renderEffects", at = @At("TAIL"))
    private void honeydusk$hudEffects(GuiGraphics graphics, net.minecraft.client.DeltaTracker delta, CallbackInfo info) { EffectTimers.draw(graphics); }

    // 1.21.1 draws the boss bars in a layer of its own: the plates follow them, from there
    public void honeydusk$plates(GuiGraphics graphics) { Helpers.draw(graphics, bossOverlay, subtitleOverlay, chat, tickCount); }

    @Inject(require = 0, method = "renderFood", at = @At("TAIL"))
    private void honeydusk$food(GuiGraphics graphics, Player player, int y, int right, CallbackInfo info) { FoodGhost.draw(graphics, player, y, right); }

    @Inject(require = 0, method = "displayScoreboardSidebar", at = @At("HEAD"))
    private void honeydusk$sidebar(GuiGraphics graphics, Objective objective, CallbackInfo info) { Helpers.sidebar(objective); }
}
