package io.github.nutant.rangelens.server;

/** Integer bounds on the closest block of a chunk, including negative chunk coordinates. */
final class ChunkRange {

    private final int originX, originZ, radiusSq, minX, maxX, maxZ;
    private int nextX, nextZ;
    int x, z;

    ChunkRange(int originX, int originZ, int radius) {
        this.originX = originX;
        this.originZ = originZ;
        radiusSq = radius * radius;
        nextX = minX = (originX - radius) >> 4;
        nextZ = (originZ - radius) >> 4;
        maxX = (originX + radius) >> 4;
        maxZ = (originZ + radius) >> 4;
    }

    boolean advance() {
        while (nextZ <= maxZ) {
            x = nextX;
            z = nextZ;
            if (++nextX > maxX) {
                nextX = minX;
                nextZ++;
            }
            int dx = distance(originX, x << 4);
            int dz = distance(originZ, z << 4);
            if (dx * dx + dz * dz <= radiusSq) return true;
        }
        return false;
    }

    private static int distance(int origin, int start) {
        return Math.max(0, Math.max(start - origin, origin - start - 15));
    }
}
