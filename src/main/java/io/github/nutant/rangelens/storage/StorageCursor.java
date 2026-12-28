package io.github.nutant.rangelens.storage;

import net.minecraft.world.item.ItemStack;

import java.util.function.ObjLongConsumer;

@FunctionalInterface
public interface StorageCursor {

    /**
     * Processes one slot, disk or disk entry on the server thread. The sink receives a
     * borrowed stack and its separate quantity. The last call may emit and return false.
     * 
     * @return whether the caller should advance again
     */
    boolean advance(ObjLongConsumer<ItemStack> sink);
}
