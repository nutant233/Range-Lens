package io.github.nutant.rangelens.network;

import io.github.nutant.rangelens.Lens;
import io.github.nutant.rangelens.TerminalItem;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;

public record Request(int id, QueryMode mode, int radius, ContainerFilter filter, Block block, ItemStack stack) {

    public boolean valid(ServerPlayer player) {
        if (radius < 1 || radius > Lens.MAX_RADIUS.get()) return false;
        if (filter == ContainerFilter.CUSTOM && (block == null || block.defaultBlockState().isAir())) return false;
        if (mode == QueryMode.TERMINAL) return stack.isEmpty() && player.isHolding(TerminalItem.TERMINAL.get());
        return !stack.isEmpty() && (!stack.hasTag() || stack.getTag().sizeInBytes() <= StoredItem.MAX_TAG_BYTES);
    }

    static Request read(FriendlyByteBuf buffer) {
        int id = buffer.readInt();
        QueryMode mode = buffer.readEnum(QueryMode.class);
        int radius = buffer.readVarInt();
        ContainerFilter filter = buffer.readEnum(ContainerFilter.class);
        Block block = filter == ContainerFilter.CUSTOM ? buffer.readById(BuiltInRegistries.BLOCK) : null;
        return new Request(id, mode, radius, filter, block, buffer.readItem());
    }

    void write(FriendlyByteBuf buffer) {
        buffer.writeInt(id);
        buffer.writeEnum(mode);
        buffer.writeVarInt(radius);
        buffer.writeEnum(filter);
        if (filter == ContainerFilter.CUSTOM) buffer.writeId(BuiltInRegistries.BLOCK, block);
        buffer.writeItem(stack);
    }
}
