package io.github.nutant.rangelens.network;

import net.minecraft.network.FriendlyByteBuf;

import it.unimi.dsi.fastutil.longs.LongArrayList;
import it.unimi.dsi.fastutil.longs.LongList;
import it.unimi.dsi.fastutil.longs.LongLists;

import java.util.Collections;
import java.util.List;

public record Result(int id, QueryMode mode, boolean reset, boolean last,
                     List<StoredItem> items, LongList positions) {

    public static Result empty(Request request) {
        return new Result(request.id(), request.mode(), true, true, Collections.emptyList(), LongLists.emptyList());
    }

    static Result read(FriendlyByteBuf buffer) {
        return new Result(buffer.readInt(), buffer.readEnum(QueryMode.class), buffer.readBoolean(), buffer.readBoolean(),
                buffer.readList(StoredItem::read), LongArrayList.wrap(buffer.readLongArray()));
    }

    void write(FriendlyByteBuf buffer) {
        buffer.writeInt(id);
        buffer.writeEnum(mode);
        buffer.writeBoolean(reset);
        buffer.writeBoolean(last);
        buffer.writeCollection(items, (buf, item) -> item.write(buf));
        buffer.writeVarInt(positions.size());
        for (int i = 0; i < positions.size(); i++) buffer.writeLong(positions.getLong(i));
    }
}
