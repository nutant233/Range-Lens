package io.github.nutant.rangelens.server;

import io.github.nutant.rangelens.storage.StorageSources;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.Container;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.properties.ChestType;

final class ContainerOpener {

    private ContainerOpener() {}

    static void open(SearchScope scope, StorageSources sources, BlockEntity target) {
        var player = scope.player();
        if (player.containerMenu != player.inventoryMenu || !scope.canOpen(target)) return;
        var level = scope.level();
        var state = target.getBlockState();
        BlockPos pos = target.getBlockPos();
        boolean paired = state.hasProperty(ChestBlock.TYPE) && state.getValue(ChestBlock.TYPE) != ChestType.SINGLE;
        BlockPos other = paired ? pos.relative(ChestBlock.getConnectedDirection(state)) : pos;
        if (!level.hasChunkAt(other)) return;
        BlockEntity partner = paired ? level.getBlockEntity(other) : target;
        if (partner == null || (paired && !scope.canOpen(partner))) return;
        MenuProvider provider = state.getMenuProvider(level, pos);
        if (provider == null && !(state.getBlock() instanceof ChestBlock) && target instanceof MenuProvider menu) {
            provider = menu;
        }
        if (pos.closerToCenterThan(player.position(), 8)) {
            if (sources.open(target, player)) return;
            if (provider != null && player.openMenu(provider).isPresent()) return;
        }
        var type = target.getType();
        if (provider == null || !player.getServer().isSingleplayerOwner(player.getGameProfile()) || (type != BlockEntityType.CHEST && type != BlockEntityType.BARREL && type != BlockEntityType.TRAPPED_CHEST)) {
            player.displayClientMessage(Component.translatable("rangelens.approach"), true);
            return;
        }
        // Preserve the vanilla provider's lock and double-chest checks before extending the reach.
        MenuProvider source = provider;
        player.openMenu(new SimpleMenuProvider((id, inventory, user) -> {
            if (!(source.createMenu(id, inventory, user) instanceof ChestMenu chest)) return null;
            Container storage = chest.getContainer();
            storage.stopOpen(user);
            return new ChestMenu(chest.getType(), id, inventory, storage, chest.getRowCount()) {

                @Override
                public boolean stillValid(Player p) {
                    return p == player && scope.canOpen(target) && (!paired || (scope.canOpen(partner) && target.getBlockState() == state));
                }
            };
        }, source.getDisplayName()));
    }
}
