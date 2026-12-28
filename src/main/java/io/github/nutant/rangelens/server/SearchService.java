package io.github.nutant.rangelens.server;

import io.github.nutant.rangelens.network.LensNetwork;
import io.github.nutant.rangelens.network.Request;
import io.github.nutant.rangelens.network.Result;
import io.github.nutant.rangelens.storage.StorageSources;

import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import com.mojang.logging.LogUtils;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public final class SearchService {

    private static final long BUDGET_NS = 1_500_000L;
    private final StorageSources sources;
    private final WorkQueue<ServerPlayer, SearchJob> jobs = new WorkQueue<>();

    public void register(IEventBus bus) {
        bus.addListener(this::tick);
        bus.addListener((ServerStoppedEvent event) -> jobs.clear());
        bus.addListener((PlayerEvent.PlayerLoggedOutEvent event) -> {
            if (event.getEntity() instanceof ServerPlayer player) jobs.cancel(player);
        });
    }

    public void submit(ServerPlayer player, Request request) {
        SearchScope scope = new SearchScope(player, player.serverLevel(), player.blockPosition(), request.radius());
        if (scope.active()) jobs.replace(player, new SearchJob(scope, sources, request));
        else LensNetwork.reply(player, Result.empty(request));
    }

    private void tick(ServerTickEvent.Post event) {
        if (jobs.isEmpty()) return;
        long start = System.nanoTime();
        for (int i = 0; i < 4096 && !jobs.isEmpty(); i++) {
            SearchJob job = jobs.next();
            try {
                if (job.advance()) jobs.cancel(job.player());
            } catch (RuntimeException failure) {
                jobs.cancel(job.player());
                LogUtils.getLogger().warn("Aborting storage query for {}", job.player().getUUID(), failure);
                job.fail();
            }
            if (System.nanoTime() - start >= BUDGET_NS) break;
        }
    }
}
