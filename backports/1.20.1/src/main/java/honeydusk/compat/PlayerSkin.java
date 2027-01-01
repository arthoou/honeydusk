package honeydusk.compat;

import com.mojang.authlib.GameProfile;
import com.mojang.authlib.minecraft.MinecraftProfileTexture;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.resources.ResourceLocation;

// the skin a player wears and the build of its arms, as 1.20.2 and later keep them together. 1.20.1 asks the player for each
public record PlayerSkin(ResourceLocation texture, Model model) {
    public enum Model { WIDE, SLIM }

    public static PlayerSkin of(AbstractClientPlayer player) {
        return new PlayerSkin(player.getSkinTextureLocation(), "slim".equals(player.getModelName()) ? Model.SLIM : Model.WIDE);
    }

    // a profile's skin once the game has it on hand
    public static CompletableFuture<Optional<PlayerSkin>> load(GameProfile profile) {
        var made = new CompletableFuture<Optional<PlayerSkin>>();
        Minecraft.getInstance().getSkinManager().registerSkins(profile, (type, location, texture) -> {
            if (type != MinecraftProfileTexture.Type.SKIN) return;
            made.complete(Optional.of(new PlayerSkin(location, "slim".equals(texture.getMetadata("model")) ? Model.SLIM : Model.WIDE)));
        }, true);
        return made;
    }
}
