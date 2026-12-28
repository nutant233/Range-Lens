package io.github.nutant.rangelens.server;

import io.github.nutant.rangelens.network.*;
import io.github.nutant.rangelens.storage.StorageCursor;
import io.github.nutant.rangelens.storage.StorageSources;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;

import it.unimi.dsi.fastutil.longs.LongArrayList;
import it.unimi.dsi.fastutil.longs.LongLists;

import java.util.ArrayList;
import java.util.Collections;
import java.util.function.Consumer;
import java.util.function.ObjLongConsumer;

/** Each step visits one chunk, block entity, inventory entry or result page. */
final class SearchJob implements ObjLongConsumer<ItemStack> {

    private static final int MAX_HITS = 256;
    private final SearchScope scope;
    private final StorageSources sources;
    private final Request request;
    private final ChunkRange chunks;
    private final TerminalIndex index;
    private final ArrayList<BlockEntity> blocks = new ArrayList<>();
    private final Consumer<BlockEntity> collectBlock = blocks::add;
    private final LongArrayList hits = new LongArrayList();
    private double nearestDistance = Double.POSITIVE_INFINITY;
    private StorageCursor cursor;
    private BlockEntity current, nearest;
    private boolean matched, limited, sending;

    SearchJob(SearchScope scope, StorageSources sources, Request request) {
        this.scope = scope;
        this.sources = sources;
        this.request = request;
        chunks = new ChunkRange(scope.origin().getX(), scope.origin().getZ(), scope.radius());
        index = request.mode() == QueryMode.TERMINAL ? new TerminalIndex(scope.level().registryAccess()) : null;
    }

    ServerPlayer player() {
        return scope.player();
    }

    boolean advance() {
        if (!scope.active()) {
            if (!player().isRemoved()) LensNetwork.reply(player(), Result.empty(request));
            return true;
        }
        if (sending) return sendPage(false);
        if (cursor != null) {
            if (current.isRemoved() || !cursor.advance(this) || matched) cursor = null;
            return false;
        }
        if (!blocks.isEmpty()) {
            current = blocks.remove(blocks.size() - 1);
            matched = false;
            if (request.filter().matches(current, request.block()) && scope.readable(current)) cursor = sources.cursor(current, index == null ? request.stack() : ItemStack.EMPTY);
            return false;
        }
        if (chunks.advance()) {
            var chunk = scope.level().getChunkSource().getChunkNow(chunks.x, chunks.z);
            // A live chunk iterator would be invalidated by block changes between ticks.
            if (chunk != null) {
                var entities = chunk.getBlockEntities();
                blocks.ensureCapacity(entities.size());
                entities.values().forEach(collectBlock);
            }
            return false;
        }
        if (limited || index != null && index.truncated()) message("rangelens.limited");
        if (index != null) {
            sending = true;
            return sendPage(true);
        }
        if (hits.isEmpty()) message("rangelens.missing");
        LensNetwork.reply(player(), new Result(request.id(), request.mode(), true, true, Collections.emptyList(), hits));
        if (request.mode() == QueryMode.OPEN && nearest != null) ContainerOpener.open(scope, sources, nearest);
        return true;
    }

    @Override
    public void accept(ItemStack stack, long amount) {
        if (index != null) {
            index.add(stack, amount);
            return;
        }
        matched = true;
        BlockPos pos = current.getBlockPos();
        double distance = scope.origin().distSqr(pos);
        if (distance < nearestDistance) {
            nearest = current;
            nearestDistance = distance;
        }
        if (hits.size() < MAX_HITS) {
            hits.add(pos.asLong());
        } else {
            limited = true;
            if (nearest == current) hits.set(MAX_HITS - 1, pos.asLong());
        }
    }

    private boolean sendPage(boolean first) {
        var page = index.takePage();
        boolean last = index.empty();
        LensNetwork.reply(player(), new Result(request.id(), request.mode(), first, last, page, LongLists.emptyList()));
        return last;
    }

    void fail() {
        message("rangelens.failed");
        LensNetwork.reply(player(), Result.empty(request));
    }

    private void message(String key) {
        player().displayClientMessage(Component.translatable(key), false);
    }
}
