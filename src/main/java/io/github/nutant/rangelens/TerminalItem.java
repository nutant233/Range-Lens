package io.github.nutant.rangelens;

import io.github.nutant.rangelens.client.Client;

import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class TerminalItem extends Item {

    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(Lens.ID);
    public static final java.util.function.Supplier<TerminalItem> TERMINAL = ITEMS.registerItem("terminal", TerminalItem::new, props -> props.stacksTo(1));

    private TerminalItem(Properties properties) {
        super(properties);
    }

    static void register(IEventBus bus) {
        ITEMS.register(bus);
        bus.addListener((BuildCreativeModeTabContentsEvent event) -> {
            if (event.getTabKey() == CreativeModeTabs.TOOLS_AND_UTILITIES) event.accept(TERMINAL.get());
        });
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (level.isClientSide()) Client.openTerminal();
        return InteractionResult.SUCCESS;
    }
}
