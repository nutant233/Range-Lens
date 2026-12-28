package io.github.nutant.rangelens.network;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.item.ItemStack;

/** The visual stack has count one. The total can exceed the vanilla stack count range. */
public record StoredItem(ItemStack stack, long amount) {

    public static final int MAX_TAG_BYTES = 32768;

    public static int componentBytes(ItemStack stack, net.minecraft.core.RegistryAccess registries) {
        var patch = stack.getComponentsPatch();
        if (patch.isEmpty()) return 0;
        var buffer = new RegistryFriendlyByteBuf(io.netty.buffer.Unpooled.buffer(), registries, net.neoforged.neoforge.network.connection.ConnectionType.NEOFORGE);
        try {
            net.minecraft.core.component.DataComponentPatch.STREAM_CODEC.encode(buffer, patch);
            return buffer.writerIndex();
        } finally {
            buffer.release();
        }
    }

    public static long add(long current, long delta) {
        return delta > Long.MAX_VALUE - current ? Long.MAX_VALUE : current + delta;
    }

    static StoredItem read(RegistryFriendlyByteBuf buffer) {
        return new StoredItem(ItemStack.OPTIONAL_STREAM_CODEC.decode(buffer), buffer.readVarLong());
    }

    void write(RegistryFriendlyByteBuf buffer) {
        ItemStack.OPTIONAL_STREAM_CODEC.encode(buffer, stack);
        buffer.writeVarLong(amount);
    }
}
