package io.github.nutant.rangelens.client;

import io.github.nutant.rangelens.network.Result;

import net.minecraft.core.BlockPos;
import net.minecraft.gizmos.*;
import net.minecraft.util.Util;
import net.minecraft.world.phys.AABB;

final class Highlights {

    private static final CuboidGizmo[] EMPTY = {};
    private static final GizmoStyle STYLE = GizmoStyle.stroke(0xff19ffd9);
    private static CuboidGizmo[] boxes = EMPTY;
    private static long expires;

    static void receive(Result result) {
        var positions = result.positions();
        boxes = new CuboidGizmo[positions.size()];
        for (int i = 0; i < boxes.length; i++) boxes[i] = new CuboidGizmo(new AABB(BlockPos.of(positions.getLong(i))).inflate(.005), STYLE, false);
        expires = Util.getMillis() + 15000L;
    }

    static void clear() {
        boxes = EMPTY;
    }

    static void tick() {
        if (boxes.length == 0) return;
        if (Util.getMillis() >= expires) {
            clear();
            return;
        }
        for (var box : boxes) Gizmos.addGizmo(box).setAlwaysOnTop();
    }
}
