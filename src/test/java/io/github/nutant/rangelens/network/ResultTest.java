package io.github.nutant.rangelens.network;

import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;

import io.netty.buffer.Unpooled;
import it.unimi.dsi.fastutil.longs.LongArrayList;
import org.junit.Test;

import java.util.Collections;
import java.util.List;

import static org.junit.Assert.*;

public class ResultTest {

    @Test
    public void packedPositionsMatchBlockPosWireFormat() {
        var positions = List.of(new BlockPos(-29999000, -64, 17), new BlockPos(0, 319, -1));
        var packed = new LongArrayList(positions.size());
        for (var pos : positions) packed.add(pos.asLong());
        var result = new Result(42, QueryMode.LOCATE, true, true, Collections.emptyList(), packed);
        var legacy = new FriendlyByteBuf(Unpooled.buffer());
        var encoded = new FriendlyByteBuf(Unpooled.buffer());
        try {
            legacy.writeInt(42);
            legacy.writeEnum(QueryMode.LOCATE);
            legacy.writeBoolean(true);
            legacy.writeBoolean(true);
            legacy.writeVarInt(0);
            legacy.writeCollection(positions, FriendlyByteBuf::writeBlockPos);
            result.write(encoded);
            assertEquals(legacy, encoded);
            assertEquals(result, Result.read(legacy));
            assertFalse(legacy.isReadable());
        } finally {
            legacy.release();
            encoded.release();
        }
    }
}
