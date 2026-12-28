package io.github.nutant.rangelens.compat.ae2;

import io.github.nutant.rangelens.storage.StorageCursor;
import io.github.nutant.rangelens.storage.StorageSources;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;

import appeng.api.config.Actionable;
import appeng.api.implementations.blockentities.IChestOrDrive;
import appeng.api.networking.security.IActionSource;
import appeng.api.stacks.AEItemKey;
import appeng.api.stacks.AEKey;
import appeng.api.storage.MEStorage;
import appeng.blockentity.storage.ChestBlockEntity;
import appeng.blockentity.storage.DriveBlockEntity;

import it.unimi.dsi.fastutil.objects.Object2LongMap;
import it.unimi.dsi.fastutil.objects.Reference2LongMap;
import lombok.RequiredArgsConstructor;

import java.util.Collections;
import java.util.Iterator;
import java.util.Map;
import java.util.function.ObjLongConsumer;

import javax.annotation.Nullable;

/** Loaded only when AE2 is present. Read the installed cells independently of the ME grid. */
public final class AeStorageSources extends StorageSources {

    @Override
    @Nullable
    public StorageCursor cursor(BlockEntity be, ItemStack target) {
        if (!(be instanceof IChestOrDrive host) || !(be instanceof DriveBlockEntity || be instanceof ChestBlockEntity)) return super.cursor(be, target);
        if (host.getCellCount() == 0) return null;
        return new Disks(host, target.isEmpty() ? null : AEItemKey.of(target));
    }

    @Override
    public boolean open(BlockEntity be, ServerPlayer player) {
        var before = player.containerMenu;
        if (be instanceof DriveBlockEntity drive) drive.openMenu(player);
        else if (be instanceof ChestBlockEntity chest) chest.openGui(player);
        else return false;
        return player.containerMenu != before && player.containerMenu != player.inventoryMenu;
    }

    @RequiredArgsConstructor
    private static final class Disks implements StorageCursor {

        private final IChestOrDrive host;
        @Nullable
        private final AEItemKey target;
        private int slot;
        private Iterator<? extends Map.Entry<AEKey, Long>> entries = Collections.emptyIterator();

        @Override
        public boolean advance(ObjLongConsumer<ItemStack> sink) {
            if (entries.hasNext()) {
                var entry = entries.next();
                // AE2 uses value keys while the GTO fork uses reference keys.
                long amount = entry instanceof Object2LongMap.Entry<?> standard ? standard.getLongValue() : ((Reference2LongMap.Entry<?>) entry).getLongValue();
                if (amount > 0 && entry.getKey() instanceof AEItemKey item) sink.accept(item.toStack(), amount);
            } else if (slot < host.getCellCount()) {
                ItemStack disk = host instanceof DriveBlockEntity drive ? drive.getInternalInventory().getStackInSlot(slot) : ((ChestBlockEntity) host).getCell();
                slot++;
                MEStorage cell = appeng.api.storage.StorageCells.getCellInventory(disk, null);
                if (cell != null) {
                    if (target == null) {
                        entries = cell.getAvailableStacks().iterator();
                    } else {
                        long amount = cell.extract(target, Long.MAX_VALUE, Actionable.SIMULATE, IActionSource.empty());
                        if (amount > 0) sink.accept(target.toStack(), amount);
                    }
                }
            }
            return entries.hasNext() || slot < host.getCellCount();
        }
    }
}
