package io.github.nutant.rangelens.network;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

import it.unimi.dsi.fastutil.longs.LongArrayList;
import it.unimi.dsi.fastutil.longs.LongList;
import it.unimi.dsi.fastutil.longs.LongLists;

import java.util.Collections;
import java.util.List;

public record Result(int id, QueryMode mode, boolean reset, boolean last,
                     List<StoredItem> items, LongList positions)
        implements CustomPacketPayload {

    static final Type<Result> TYPE = new Type<>(Identifier.fromNamespaceAndPath("rangelens", "result"));

    @Override
    public Type<Result> type() {
        return TYPE;
    }

    public static Result empty(Request request) {
        return new Result(request.id(), request.mode(), true, true, Collections.emptyList(), LongLists.emptyList());
    }

    static Result read(RegistryFriendlyByteBuf buffer) {
        int id = buffer.readInt();
        QueryMode mode = buffer.readEnum(QueryMode.class);
        boolean reset = buffer.readBoolean(), last = buffer.readBoolean();
        int count = buffer.readVarInt();
        if (count < 0 || count > 128) throw new io.netty.handler.codec.DecoderException("Invalid terminal page length");
        var items = new java.util.ArrayList<StoredItem>(count);
        for (int i = 0; i < count; i++) items.add(StoredItem.read(buffer));
        return new Result(id, mode, reset, last, items, LongArrayList.wrap(buffer.readLongArray()));
    }

    void write(RegistryFriendlyByteBuf buffer) {
        buffer.writeInt(id);
        buffer.writeEnum(mode);
        buffer.writeBoolean(reset);
        buffer.writeBoolean(last);
        buffer.writeVarInt(items.size());
        for (var item : items) item.write(buffer);
        buffer.writeVarInt(positions.size());
        for (int i = 0; i < positions.size(); i++) buffer.writeLong(positions.getLong(i));
    }
}
