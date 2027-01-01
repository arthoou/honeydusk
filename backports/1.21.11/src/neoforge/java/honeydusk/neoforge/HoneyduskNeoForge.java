package honeydusk.neoforge;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.loading.FMLPaths;
import honeydusk.Honeydusk;

@Mod(value = "honeydusk", dist = Dist.CLIENT)
public final class HoneyduskNeoForge {
    public HoneyduskNeoForge() {
        Honeydusk.start(FMLPaths.CONFIGDIR.get());
        // NeoForge keeps the tints of the blocks in a map of its own
        honeydusk.compat.Tints.lookup = state -> ((honeydusk.mixin.neoforge.BlockColorsNeoForgeMixin) net.minecraft.client.Minecraft.getInstance().getBlockColors())
                .honeydusk$byBlock().get(state.getBlock()) != null;
        honeydusk.compat.Audit.start();
    }
}