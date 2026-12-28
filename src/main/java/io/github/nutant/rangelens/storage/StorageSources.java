package io.github.nutant.rangelens.storage;

import io.github.nutant.rangelens.compat.ae2.AeStorageSources;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.wrapper.InvWrapper;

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
        IItemHandler handler = be instanceof ChestBlockEntity chest ? new InvWrapper(chest) : be.getLevel().getCapability(Capabilities.ItemHandler.BLOCK, be.getBlockPos(), null);
        return handler == null ? null : new Slots(handler, target);
    }

    public boolean open(BlockEntity be, ServerPlayer player) {
        return false;
    }

    @RequiredArgsConstructor
    private static final class Slots implements StorageCursor {

        private final IItemHandler handler;
        private final ItemStack target;
        private int slot;

        @Override
        public boolean advance(ObjLongConsumer<ItemStack> sink) {
            int size = handler.getSlots();
            if (slot >= size) return false;
            ItemStack stack = handler.getStackInSlot(slot++);
            if (!stack.isEmpty() && (target.isEmpty() || ItemStack.isSameItemSameComponents(stack, target))) {
                sink.accept(stack, stack.getCount());
            }
            return slot < size;
        }
    }
}
