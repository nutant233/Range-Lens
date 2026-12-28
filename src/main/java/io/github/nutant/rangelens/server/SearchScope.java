package io.github.nutant.rangelens.server;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;

record SearchScope(ServerPlayer player, ServerLevel level, BlockPos origin, int radius) {

    boolean active() {
        return !player.isRemoved() && player.isAlive() && !player.isSpectator() && player.serverLevel() == level;
    }

    boolean readable(BlockEntity be) {
        BlockPos pos = be.getBlockPos();
        if (be.isRemoved() || origin.distSqr(pos) > radius * radius || !level.hasChunkAt(pos) || !level.getWorldBorder().isWithinBounds(pos) || !level.mayInteract(player, pos)) return false;
        if (be instanceof RandomizableContainerBlockEntity loot && loot.getLootTable() != null) return false;
        return !(be instanceof BaseContainerBlockEntity container) || container.canOpen(player);
    }

    boolean canOpen(BlockEntity be) {
        return active() && readable(be) && player.blockPosition().distSqr(be.getBlockPos()) <= radius * radius && level.getBlockEntity(be.getBlockPos()) == be;
    }
}
