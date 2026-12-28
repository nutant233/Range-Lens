package io.github.nutant.rangelens;

import io.github.nutant.rangelens.client.Client;
import io.github.nutant.rangelens.network.LensNetwork;
import io.github.nutant.rangelens.server.SearchService;
import io.github.nutant.rangelens.storage.StorageSources;

import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.common.ForgeConfigSpec;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.fml.loading.FMLEnvironment;

@Mod(Lens.ID)
public final class Lens {

    public static final String ID = "rangelens";

    public static final int DEFAULT_RADIUS = 256;
    // ChunkRange sums two squared distances using signed ints.
    public static final ForgeConfigSpec.IntValue MAX_RADIUS = new ForgeConfigSpec.Builder()
            .comment("Maximum search radius in blocks. Only loaded chunks are searched.")
            .defineInRange("maxRadius", DEFAULT_RADIUS, 1, 32767);
    static final ForgeConfigSpec SERVER_CONFIG = MAX_RADIUS.next().build();

    public Lens() {
        ModLoadingContext.get().registerConfig(ModConfig.Type.SERVER, SERVER_CONFIG);
        var modBus = FMLJavaModLoadingContext.get().getModEventBus();
        TerminalItem.register(modBus);
        SearchService searches = new SearchService(StorageSources.create());
        searches.register(MinecraftForge.EVENT_BUS);
        LensNetwork.register(searches::submit);
        if (FMLEnvironment.dist == Dist.CLIENT) {
            Client.init(modBus);
        }
    }
}
