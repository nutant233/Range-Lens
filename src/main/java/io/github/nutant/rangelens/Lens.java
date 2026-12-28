package io.github.nutant.rangelens;

import io.github.nutant.rangelens.client.Client;
import io.github.nutant.rangelens.network.LensNetwork;
import io.github.nutant.rangelens.server.SearchService;
import io.github.nutant.rangelens.storage.StorageSources;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.common.ModConfigSpec;
import net.neoforged.neoforge.common.NeoForge;

@Mod(Lens.ID)
public final class Lens {

    public static final String ID = "rangelens";

    // ChunkRange sums two squared distances using signed ints.
    public static final ModConfigSpec.IntValue MAX_RADIUS = new ModConfigSpec.Builder()
            .comment("Maximum search radius in blocks. Only loaded chunks are searched.")
            .defineInRange("maxRadius", 256, 1, 32767);
    static final ModConfigSpec SERVER_CONFIG = MAX_RADIUS.next().build();

    public Lens(net.neoforged.bus.api.IEventBus modBus, net.neoforged.fml.ModContainer container) {
        container.registerConfig(ModConfig.Type.SYNCED, SERVER_CONFIG, "rangelens-server.toml");
        TerminalItem.register(modBus);
        SearchService searches = new SearchService(StorageSources.create());
        searches.register(NeoForge.EVENT_BUS);
        modBus.addListener((net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent event) -> LensNetwork.register(event, searches::submit));
        if (FMLEnvironment.getDist() == Dist.CLIENT) {
            Client.init(modBus);
        }
    }
}
