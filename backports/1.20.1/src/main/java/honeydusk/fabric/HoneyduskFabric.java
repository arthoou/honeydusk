package honeydusk.fabric;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.loader.api.FabricLoader;
import honeydusk.Honeydusk;

public final class HoneyduskFabric implements ClientModInitializer {
    @Override public void onInitializeClient() {
        Honeydusk.start(FabricLoader.getInstance().getConfigDir());
        honeydusk.compat.Tints.lookup = state -> ((honeydusk.mixin.BlockColorsAccess) net.minecraft.client.Minecraft.getInstance().getBlockColors())
                .honeydusk$colors().byId(net.minecraft.core.registries.BuiltInRegistries.BLOCK.getId(state.getBlock())) != null;
        honeydusk.compat.Audit.start();
    }
}
