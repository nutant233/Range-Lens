package io.github.nutant.rangelens.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.item.ItemStack;

import java.io.DataOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.io.UncheckedIOException;

/** The visual stack has count one. The total can exceed the vanilla stack count range. */
public record StoredItem(ItemStack stack, long amount) {

    public static final int MAX_TAG_BYTES = 32768;

    public static int tagBytes(ItemStack stack) {
        if (!stack.hasTag()) return 0;
        var counter = new DataOutputStream(OutputStream.nullOutputStream());
        try {
            stack.getTag().write(counter);
            return counter.size();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    public static ItemStack single(ItemStack stack) {
        ItemStack copy = stack.copy();
        copy.setCount(1);
        return copy;
    }

    public static long add(long current, long delta) {
        return delta > Long.MAX_VALUE - current ? Long.MAX_VALUE : current + delta;
    }

    static StoredItem read(FriendlyByteBuf buffer) {
        return new StoredItem(buffer.readItem(), buffer.readVarLong());
    }

    void write(FriendlyByteBuf buffer) {
        buffer.writeItem(stack);
        buffer.writeVarLong(amount);
    }
}
