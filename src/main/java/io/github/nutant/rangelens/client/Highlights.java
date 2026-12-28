package io.github.nutant.rangelens.client;

import io.github.nutant.rangelens.network.Result;

import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource.BufferSource;
import net.minecraft.client.renderer.RenderStateShard;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.RenderType.CompositeState;
import net.minecraft.core.BlockPos;
import net.minecraftforge.client.event.RenderLevelStageEvent;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexFormat;
import it.unimi.dsi.fastutil.longs.LongList;
import it.unimi.dsi.fastutil.longs.LongLists;

final class Highlights {

    private static LongList positions = LongLists.emptyList();

    // RenderStateShard exposes the vanilla line states to subclasses.
    private static final class Lines extends RenderStateShard {

        private Lines() {
            super("rangelens:lines", () -> {}, () -> {});
        }

        private static final RenderType TYPE = RenderType.create("rangelens:through_walls_lines",
                DefaultVertexFormat.POSITION_COLOR_NORMAL, VertexFormat.Mode.LINES, 256, false, false,
                CompositeState.builder()
                        .setShaderState(RenderStateShard.RENDERTYPE_LINES_SHADER)
                        .setLineState(RenderStateShard.DEFAULT_LINE)
                        .setLayeringState(RenderStateShard.VIEW_OFFSET_Z_LAYERING)
                        .setTransparencyState(RenderStateShard.TRANSLUCENT_TRANSPARENCY)
                        .setDepthTestState(RenderStateShard.NO_DEPTH_TEST)
                        .setCullState(RenderStateShard.NO_CULL)
                        .setLightmapState(RenderStateShard.NO_LIGHTMAP)
                        .setWriteMaskState(RenderStateShard.COLOR_WRITE)
                        .createCompositeState(false));
    }

    private static long expires;

    static void receive(Result result) {
        positions = result.positions();
        expires = Util.getMillis() + 15_000L;
    }

    static void expire() {
        if (!positions.isEmpty() && Util.getMillis() >= expires) clear();
    }

    static void clear() {
        positions = LongLists.emptyList();
    }

    static void render(RenderLevelStageEvent event) {
        // Forge 1.20.1 passes the projection stack at AFTER_LEVEL. Use the world view here.
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES || positions.isEmpty()) return;
        PoseStack pose = event.getPoseStack();
        var camera = event.getCamera().getPosition();
        BufferSource buffers = Minecraft.getInstance().renderBuffers().bufferSource();
        var lines = buffers.getBuffer(Lines.TYPE);
        for (int i = 0, size = positions.size(); i < size; i++) {
            long packed = positions.getLong(i);
            double x = BlockPos.getX(packed) - camera.x;
            double y = BlockPos.getY(packed) - camera.y;
            double z = BlockPos.getZ(packed) - camera.z;
            LevelRenderer.renderLineBox(pose, lines, x - .005, y - .005, z - .005,
                    x + 1.005, y + 1.005, z + 1.005, .1F, 1F, .85F, 1F);
        }
        // NO_DEPTH_TEST leaves the particle pass's enabled depth test unchanged.
        RenderSystem.disableDepthTest();
        try {
            buffers.endBatch(Lines.TYPE);
        } finally {
            RenderSystem.enableDepthTest();
        }
    }
}
