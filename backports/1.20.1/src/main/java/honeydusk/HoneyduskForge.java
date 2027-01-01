package honeydusk;

import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.loading.FMLEnvironment;
import net.minecraftforge.common.MinecraftForge;

@Mod("honeydusk")
public final class HoneyduskForge {
    public HoneyduskForge() {
        if (FMLEnvironment.dist == Dist.CLIENT) ClientEvents.register();
    }

    private static final class ClientEvents {
        static void register() {
            MinecraftForge.EVENT_BUS.register(new HoneyduskClient());
        }
    }
}
