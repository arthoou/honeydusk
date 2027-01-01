package honeydusk.forge;

import honeydusk.Honeydusk;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterClientTooltipComponentFactoriesEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.loading.FMLEnvironment;
import net.minecraftforge.fml.loading.FMLPaths;

@Mod("honeydusk")
public final class HoneyduskForge {
    public HoneyduskForge() {
        if (FMLEnvironment.dist != Dist.CLIENT) return;
        Honeydusk.start(FMLPaths.CONFIGDIR.get());
        // Forge 1.20.1 keeps the tints of the blocks in a map of its own, by registry delegate
        honeydusk.compat.Tints.lookup = state -> {
            var colors = (honeydusk.mixin.forge.BlockColorsForgeMixin) net.minecraft.client.Minecraft.getInstance().getBlockColors();
            var byHolder = colors.honeydusk$byHolder();
            return byHolder.containsKey(net.minecraftforge.registries.ForgeRegistries.BLOCKS.getDelegateOrThrow(state.getBlock()))
                    || byHolder.containsKey(state.getBlock().builtInRegistryHolder());
        };
        honeydusk.compat.Audit.start();
    }

    // Forge cannot inject into an interface method with the Mixin of 1.20.1, so the tooltip component is registered here
    @Mod.EventBusSubscriber(modid = "honeydusk", bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
    public static final class ClientEvents {
        @SubscribeEvent
        public static void tooltips(RegisterClientTooltipComponentFactoriesEvent event) {
            event.register(honeydusk.hud.Peek.class, peek -> peek);
        }
    }
}
