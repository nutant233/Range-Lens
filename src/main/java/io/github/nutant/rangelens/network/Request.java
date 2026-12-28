package io.github.nutant.rangelens.network;

import io.github.nutant.rangelens.Lens;
import io.github.nutant.rangelens.TerminalItem;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;

public record Request(int id, QueryMode mode, int radius, ContainerFilter filter, @org.jetbrains.annotations.Nullable Block block, @org.jetbrains.annotations.Nullable ItemStack stack) implements CustomPacketPayload {

    static final Type<Request> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath("rangelens", "request"));

    @Override
    public Type<Request> type() {
        return TYPE;
    }

    public boolean valid(ServerPlayer player) {
        if (radius < 1 || radius > Lens.MAX_RADIUS.get()) return false;
        if (filter == ContainerFilter.CUSTOM && (block == null || block.defaultBlockState().isAir())) return false;
        if (mode == QueryMode.TERMINAL) return player.isHolding(TerminalItem.TERMINAL.get());
        return !stack.isEmpty() && StoredItem.componentBytes(stack, player.registryAccess()) <= StoredItem.MAX_TAG_BYTES;
    }

    static Request read(RegistryFriendlyByteBuf buffer) {
        int id = buffer.readInt();
        QueryMode mode = buffer.readEnum(QueryMode.class);
        int radius = buffer.readVarInt();
        ContainerFilter filter = buffer.readEnum(ContainerFilter.class);
        Block block = filter == ContainerFilter.CUSTOM ? BuiltInRegistries.BLOCK.byId(buffer.readVarInt()) : null;
        return new Request(id, mode, radius, filter, block, mode == QueryMode.TERMINAL ? null : ItemStack.STREAM_CODEC.decode(buffer));
    }

    void write(RegistryFriendlyByteBuf buffer) {
        buffer.writeInt(id);
        buffer.writeEnum(mode);
        buffer.writeVarInt(radius);
        buffer.writeEnum(filter);
        if (filter == ContainerFilter.CUSTOM) buffer.writeVarInt(BuiltInRegistries.BLOCK.getId(block));
        if (mode != QueryMode.TERMINAL) ItemStack.STREAM_CODEC.encode(buffer, stack);
    }
}
