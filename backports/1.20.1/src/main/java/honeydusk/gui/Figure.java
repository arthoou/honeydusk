package honeydusk.gui;

import com.mojang.blaze3d.platform.Lighting;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.math.Axis;
import honeydusk.render.Picture;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.DefaultPlayerSkin;
import honeydusk.compat.PlayerSkin;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.entity.SkullBlockEntity;

// the figure of Honeydusk's author in the menus, in the skin they wear today
final class Figure {
    private static final String NAME = "Exocutor";
    private static ResourceLocation own;
    private static CompletableFuture<Optional<PlayerSkin>> asked;

    // what the figure wears until the game has fetched its skin of today
    private static ResourceLocation own() {
        if (own == null) {
            own = DefaultPlayerSkin.getDefaultSkin();
            try (var stream = Figure.class.getResourceAsStream("/assets/honeydusk/textures/gui/author.png")) {
                var name = new ResourceLocation("honeydusk", "gui_author");
                Picture.show("Honeydusk author", name, NativeImage.read(stream));
                own = name;
            } catch (java.io.IOException | RuntimeException unreadable) {
                // the game's own figure stands in
            }
        }
        return own;
    }

    private static PlayerSkin skin() {
        if (asked == null) {
            var found = new CompletableFuture<com.mojang.authlib.GameProfile>();
            SkullBlockEntity.updateGameprofile(new com.mojang.authlib.GameProfile(null, NAME), found::complete);
            asked = found.thenCompose(profile -> profile == null || !profile.isComplete() ? CompletableFuture.completedFuture(Optional.<PlayerSkin>empty())
                    : PlayerSkin.load(profile)).exceptionally(failed -> Optional.empty());
        }
        var known = asked.getNow(Optional.empty());
        return known == null ? null : known.orElse(null);
    }

    private static PlayerModel<LivingEntity> wide, slim;
    // the figure as a whole: its width and height, how far down it goes in pixels of the model, and its lean
    private static float across = 1.0f, high = 1.0f, down, lean;

    static void whole(float wide, float tall, float lowered, float leaning) {
        across = wide;
        high = tall;
        down = lowered;
        lean = leaning;
    }

    private Figure() {}

    static PlayerModel<LivingEntity> model() {
        if (wide == null) {
            var models = Minecraft.getInstance().getEntityModels();
            wide = new PlayerModel<>(models.bakeLayer(ModelLayers.PLAYER), false);
            slim = new PlayerModel<>(models.bakeLayer(ModelLayers.PLAYER_SLIM), true);
        }
        var skin = skin();
        return skin == null || skin.model() == PlayerSkin.Model.SLIM ? slim : wide;
    }

    // the figure in a box of the menu: so many pixels to a block, leaning back by the tilt and turned by the turn (degrees),
    // its middle the pivot (in blocks) above its feet. 1.21.1 draws it straight into the menu
    static void draw(GuiGraphics graphics, PlayerModel<LivingEntity> model, float scale, float tilt, float turn, float pivot, int left, int top, int right, int bottom) {
        if (graphics instanceof Canvas canvas) canvas.settle();
        var skin = skin();
        var texture = skin == null ? own() : skin.texture();
        graphics.flush();
        graphics.enableScissor(left, top, right, bottom);
        var pose = graphics.pose();
        pose.pushPose();
        pose.translate((left + right) / 2.0f, (top + bottom) / 2.0f, 150.0f);
        pose.scale(scale, scale, -scale);
        pose.translate(0.0f, pivot, 0.0f);
        pose.mulPose(Axis.XP.rotationDegrees(tilt));
        pose.mulPose(Axis.YP.rotationDegrees(turn));
        // a model stands on its head in its own space, a block and a half above its feet
        pose.translate(0.0f, -1.501f, 0.0f);
        pose.translate(0.0f, down / 16.0f, 0.0f);
        pose.mulPose(Axis.ZP.rotation(lean));
        pose.scale(across, high, across);
        Lighting.setupForEntityInInventory();
        model.young = false;
        model.setAllVisible(true);
        model.renderToBuffer(pose, graphics.bufferSource().getBuffer(RenderType.entityTranslucent(texture)), LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, 1.0f, 1.0f, 1.0f, 1.0f);
        graphics.flush();
        Lighting.setupFor3DItems();
        pose.popPose();
        graphics.disableScissor();
    }
}
