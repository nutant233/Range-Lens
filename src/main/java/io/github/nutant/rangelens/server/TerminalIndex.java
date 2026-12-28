package io.github.nutant.rangelens.server;

import io.github.nutant.rangelens.network.StoredItem;

import net.minecraft.world.item.ItemStack;

import it.unimi.dsi.fastutil.Hash;
import it.unimi.dsi.fastutil.objects.Object2LongLinkedOpenCustomHashMap;

import java.util.ArrayList;

/** Only owned copies become keys. Inventory stacks can change between server ticks. */
@lombok.RequiredArgsConstructor
final class TerminalIndex {

    private final net.minecraft.core.RegistryAccess registries;

    private static final int MAX_TYPES = 8192;
    private static final int PAGE_BYTES = 48000;
    private static final int MAX_BYTES = 8 * 1024 * 1024;
    private static final Hash.Strategy<ItemStack> IDENTITY = new Hash.Strategy<>() {

        @Override
        public int hashCode(ItemStack stack) {
            return ItemStack.hashItemAndComponents(stack);
        }

        @Override
        public boolean equals(ItemStack a, ItemStack b) {
            return a == b || a != null && b != null && ItemStack.isSameItemSameComponents(a, b);
        }
    };
    private final Object2LongLinkedOpenCustomHashMap<ItemStack> totals = new Object2LongLinkedOpenCustomHashMap<>(IDENTITY);
    private int estimatedBytes;
    private boolean truncated;

    void add(ItemStack stack, long amount) {
        if (amount <= 0 || stack.isEmpty()) return;
        long existing = totals.getLong(stack);
        if (existing > 0) {
            totals.put(stack, StoredItem.add(existing, amount));
            return;
        }
        int size = tagBytes(stack);
        if (totals.size() >= MAX_TYPES || size > StoredItem.MAX_TAG_BYTES || estimatedBytes + size > MAX_BYTES) {
            truncated = true;
            return;
        }
        totals.put(stack.copyWithCount(1), amount);
        estimatedBytes += size;
    }

    private int tagBytes(ItemStack stack) {
        return StoredItem.componentBytes(stack, registries);
    }

    boolean truncated() {
        return truncated;
    }

    boolean empty() {
        return totals.isEmpty();
    }

    ArrayList<StoredItem> takePage() {
        ArrayList<StoredItem> page = new ArrayList<>(Math.min(totals.size(), 128));
        int bytes = 0;
        while (!totals.isEmpty() && page.size() < 128) {
            ItemStack stack = totals.firstKey();
            int size = tagBytes(stack) + 16;
            if (bytes + size > PAGE_BYTES && !page.isEmpty()) break;
            page.add(new StoredItem(stack, totals.removeFirstLong()));
            bytes += size;
        }
        return page;
    }
}
