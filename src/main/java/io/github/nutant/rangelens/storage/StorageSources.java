package io.github.nutant.rangelens.storage;

import io.github.nutant.rangelens.compat.ae2.AeStorageSources;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.item.VanillaContainerWrapper;

import lombok.RequiredArgsConstructor;
import org.jetbrains.annotations.Nullable;

import java.util.function.ObjLongConsumer;

public class StorageSources {

    protected StorageSources() {}

    public static StorageSources create() {
        if (ModList.get().isLoaded("ae2")) return new AeStorageSources();
        return new StorageSources();
    }

    /** An empty target requests all items. The caller checks access before reading a block. */
    @Nullable
    public StorageCursor cursor(BlockEntity be, ItemStack target) {
        // Each physical half appears in the chunk scan. Forge's combined capability would count both twice.
        ResourceHandler<ItemResource> handler = be instanceof ChestBlockEntity chest ? VanillaContainerWrapper.of(chest) : be.getLevel().getCapability(Capabilities.Item.BLOCK, be.getBlockPos(), null);
        return handler == null ? null : new Slots(handler, target);
    }

    public boolean open(BlockEntity be, ServerPlayer player) {
        return false;
    }

    @RequiredArgsConstructor
    private static final class Slots implements StorageCursor {

        private final ResourceHandler<ItemResource> handler;
        private final ItemStack target;
        private int slot;

        @Override
        public boolean advance(ObjLongConsumer<ItemStack> sink) {
            int size = handler.size();
            if (slot >= size) return false;
            ItemResource resource = handler.getResource(slot);
            if (!resource.isEmpty() && (target.isEmpty() || resource.matches(target))) {
                sink.accept(resource.toStack(), handler.getAmountAsLong(slot));
            }
            return ++slot < size;
        }
    }
}
