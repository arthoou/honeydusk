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

    @Shadow private int screenWidth;
    @Shadow private int screenHeight;
    @Shadow private Player getCameraPlayer() { throw new AssertionError(); }
    @Shadow private net.minecraft.world.entity.LivingEntity getPlayerVehicleWithHealth() { throw new AssertionError(); }
    @Shadow private int getVehicleMaxHearts(net.minecraft.world.entity.LivingEntity vehicle) { throw new AssertionError(); }

    // 1.20.1 draws the camera's overlays at the top of render, right before it asks for the player's game mode
    @Inject(require = 1, method = "render", at = @At(value = "INVOKE", ordinal = 0,
            target = "Lnet/minecraft/client/multiplayer/MultiPlayerGameMode;getPlayerMode()Lnet/minecraft/world/level/GameType;"))
    private void honeydusk$hudEdges(GuiGraphics graphics, float partialTick, CallbackInfo info) { LowHealth.draw(graphics); }

    @Inject(require = 1, method = "renderEffects", at = @At("TAIL"))
    private void honeydusk$hudEffects(GuiGraphics graphics, CallbackInfo info) { EffectTimers.draw(graphics); }

    // 1.21.1 draws the boss bars in a layer of its own: the plates follow them, from there
    public void honeydusk$plates(GuiGraphics graphics) { Helpers.draw(graphics, bossOverlay, subtitleOverlay, chat, tickCount); }

    // 1.20.1 draws the food row inside renderPlayerHealth, where no mount shows its hearts instead
    @Inject(require = 1, method = "renderPlayerHealth", at = @At("TAIL"))
    private void honeydusk$food(GuiGraphics graphics, CallbackInfo info) {
        var player = getCameraPlayer();
        if (player != null && getVehicleMaxHearts(getPlayerVehicleWithHealth()) == 0) FoodGhost.draw(graphics, player, screenHeight - 39, screenWidth / 2 + 91);
    }

    @Inject(require = 1, method = "displayScoreboardSidebar", at = @At("HEAD"))
    private void honeydusk$sidebar(GuiGraphics graphics, Objective objective, CallbackInfo info) { Helpers.sidebar(objective); }
}
