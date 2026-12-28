package io.github.nutant.rangelens.network;

import net.minecraft.network.RegistryFriendlyByteBuf;

import io.netty.buffer.Unpooled;
import org.junit.Test;

import static org.junit.Assert.*;

public class RequestTest {

    @Test
    public void terminalRequestPreservesPresetFilter() {
        var buffer = new RegistryFriendlyByteBuf(Unpooled.buffer(), null);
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
