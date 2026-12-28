package io.github.nutant.rangelens.server;

import io.github.nutant.rangelens.network.StoredItem;

import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import org.junit.Test;

import static org.junit.Assert.*;

public class SearchTest {

    private static long key(int x, int z) {
        return ((long) x << 32) | (z & 0xffffffffL);
    }

    @Test
    public void scanMatchesBruteForceIncludingNegativeEdges() {
        for (int origin : new int[] { -33, -16, -1, 0, 15, 16, 29999000 }) {
            for (int r : new int[] { 1, 15, 16, 17, 32, 127, 256, 512 }) {
                LongOpenHashSet expected = new LongOpenHashSet();
                for (int dx = -r; dx <= r; dx++) {
                    for (int dz = -r; dz <= r; dz++) {
                        if (dx * dx + dz * dz <= r * r)
                            expected.add(key(Math.floorDiv(origin + dx, 16), Math.floorDiv(-origin + dz, 16)));
                    }
                }
                ChunkRange chunks = new ChunkRange(origin, -origin, r);
                while (chunks.advance()) assertTrue(expected.remove(key(chunks.x, chunks.z)));
                assertTrue(expected.isEmpty());
                assertFalse(chunks.advance());
            }
        }
    }

    @Test
    public void replacingOwnerDoesNotStarveOtherPlayers() {
        WorkQueue<Object, String> queue = new WorkQueue<>();
        Object a = new Object(), b = new Object();
        queue.replace(a, "old");
        queue.replace(b, "other");
        queue.replace(a, "new");
        assertEquals("other", queue.next());
        assertEquals("new", queue.next());
        assertEquals("other", queue.next());
        queue.cancel(b);
        assertEquals("new", queue.next());
        queue.clear();
        assertTrue(queue.isEmpty());
    }

    @Test
    public void diskCountPreservesLongAndSaturates() {
        assertEquals(4294967294L, StoredItem.add(Integer.MAX_VALUE, Integer.MAX_VALUE));
        assertEquals(Long.MAX_VALUE, StoredItem.add(Long.MAX_VALUE - 2, 3));
    }
}
