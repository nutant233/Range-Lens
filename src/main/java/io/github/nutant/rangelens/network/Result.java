package io.github.nutant.rangelens.network;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

import it.unimi.dsi.fastutil.longs.LongArrayList;
import it.unimi.dsi.fastutil.longs.LongList;
import it.unimi.dsi.fastutil.longs.LongLists;

import java.util.Collections;
import java.util.List;

public record Result(int id, QueryMode mode, boolean reset, boolean last,
                     List<StoredItem> items, LongList positions)
        implements CustomPacketPayload {

    static final Type<Result> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath("rangelens", "result"));

    @Override
    public Type<Result> type() {
        return TYPE;
    }

    public static Result empty(Request request) {
        return new Result(request.id(), request.mode(), true, true, Collections.emptyList(), LongLists.emptyList());
    }

    static Result read(RegistryFriendlyByteBuf buffer) {
        return new Result(buffer.readInt(), buffer.readEnum(QueryMode.class), buffer.readBoolean(), buffer.readBoolean(),
                buffer.readList(buf -> StoredItem.read(buffer)), LongArrayList.wrap(buffer.readLongArray()));
    }

    void write(RegistryFriendlyByteBuf buffer) {
        buffer.writeInt(id);
        buffer.writeEnum(mode);
        buffer.writeBoolean(reset);
        buffer.writeBoolean(last);
        buffer.writeCollection(items, (buf, item) -> item.write(buffer));
        buffer.writeVarInt(positions.size());
        for (int i = 0; i < positions.size(); i++) buffer.writeLong(positions.getLong(i));
    }
}
