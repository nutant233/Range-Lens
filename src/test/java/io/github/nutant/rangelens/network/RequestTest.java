package io.github.nutant.rangelens.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.item.ItemStack;

import io.netty.buffer.Unpooled;
import org.junit.Test;

import static org.junit.Assert.*;

public class RequestTest {

    @Test
    public void terminalRequestPreservesPresetFilter() {
        // The vanilla stack codec needs a running Forge registry. Only exercise the request header here.
        var buffer = new FriendlyByteBuf(Unpooled.buffer()) {

            @Override
            public FriendlyByteBuf writeItem(ItemStack stack) {
                writeBoolean(false);
                return this;
            }

            @Override
            public ItemStack readItem() {
                assertFalse(readBoolean());
                return null;
            }
        };
        try {
            for (var filter : ContainerFilter.values()) {
                if (filter == ContainerFilter.CUSTOM) continue;
                var request = new Request(13, QueryMode.TERMINAL, 256, filter, null, null);
                request.write(buffer);
                assertEquals(request, Request.read(buffer));
                assertFalse(buffer.isReadable());
            }
        } finally {
            buffer.release();
        }
    }
}
