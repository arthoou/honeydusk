package honeydusk.forge;

import honeydusk.Honeydusk;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.loading.FMLEnvironment;
import net.minecraftforge.fml.loading.FMLPaths;

// Honeydusk has no Forge build of its own; this starts it on Forge the way the NeoForge entry point does
@Mod("honeydusk")
public final class HoneyduskForge {
    public HoneyduskForge() {
        if (FMLEnvironment.dist != Dist.CLIENT) return;
        Honeydusk.start(FMLPaths.CONFIGDIR.get());
        // Forge keeps the tints of the blocks in a map of its own
        honeydusk.compat.Tints.lookup = state -> {
            var colors = (honeydusk.mixin.forge.BlockColorsForgeMixin) net.minecraft.client.Minecraft.getInstance().getBlockColors();
            var byHolder = colors.honeydusk$byHolder();
            // Forge registers these under its own registry delegate, which is not the built-in holder
            return byHolder.containsKey(net.minecraftforge.registries.ForgeRegistries.BLOCKS.getDelegateOrThrow(state.getBlock()))
                    || byHolder.containsKey(state.getBlock().builtInRegistryHolder());
        };
        honeydusk.compat.Audit.start();
    }
}
