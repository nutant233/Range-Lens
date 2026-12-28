package io.github.nutant.rangelens.network;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.*;

public enum ContainerFilter {

    ALL,
    CHESTS,
    BARRELS,
    SHULKERS,
    HOPPERS,
    FURNACES,
    CUSTOM;

    public boolean matches(BlockEntity entity, Block block) {
        return switch (this) {
            case ALL -> true;
            case CUSTOM -> entity.getBlockState().is(block);
            case CHESTS -> entity instanceof ChestBlockEntity;
            case BARRELS -> entity instanceof BarrelBlockEntity;
            case SHULKERS -> entity instanceof ShulkerBoxBlockEntity;
            case HOPPERS -> entity instanceof HopperBlockEntity;
            case FURNACES -> entity instanceof AbstractFurnaceBlockEntity;
        };
    }
}
