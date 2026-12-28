package io.github.nutant.rangelens.client;

import io.github.nutant.rangelens.network.ContainerFilter;
import io.github.nutant.rangelens.network.LensNetwork;
import io.github.nutant.rangelens.network.QueryMode;
import io.github.nutant.rangelens.network.Request;
import io.github.nutant.rangelens.network.Result;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.gui.ForgeIngameGui;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

public final class Client {

    private static final Component SEARCHING = new net.minecraft.network.chat.TranslatableComponent("screen.rangelens.loading");
    private static int sequence;
    private static QueryMode pending;
    private static ClientLevel level;

    private Client() {}

    public static void init(IEventBus modBus) {
        modBus.addListener(Client::registerOverlays);
        IEventBus bus = MinecraftForge.EVENT_BUS;
        bus.addListener(ClientKeys::keyPressed);
        bus.addListener(Highlights::render);
        bus.addListener(Client::tick);
        bus.addListener(Client::logout);
    }

    private static void registerOverlays(FMLClientSetupEvent event) {
        event.enqueueWork(() -> {
            ClientKeys.register();
            net.minecraftforge.client.gui.OverlayRegistry.registerOverlayAbove(ForgeIngameGui.RECORD_OVERLAY_ELEMENT, "searching", (gui, graphics, partialTick, width, height) -> {
                if (pending == null) return;
                Minecraft mc = Minecraft.getInstance();
                if (mc.options.hideGui || mc.screen instanceof TerminalScreen) return;
                // Leave one line above Forge's action bar, including extra health rows.
                int actionBar = Math.max(68, Math.max(gui.left_height, gui.right_height) + 9);
                net.minecraft.client.gui.GuiComponent.drawCenteredString(graphics, mc.font, SEARCHING, width / 2, height - actionBar - 16, 0x55FFFF);
            });
        });
    }

    private static void tick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getInstance();
        if (level != mc.level) {
            clear();
            level = mc.level;
        }
        ClientKeys.tick(mc);
        Highlights.expire();
    }

    private static void logout(ClientPlayerNetworkEvent.LoggedOutEvent event) {
        clear();
    }

    private static void clear() {
        pending = null;
        level = null;
        Highlights.clear();
    }

    public static void openTerminal() {
        Minecraft.getInstance().setScreen(new TerminalScreen());
        refresh(ContainerFilter.ALL, null);
    }

    static void refresh(ContainerFilter filter, Block block) {
        send(QueryMode.TERMINAL, ItemStack.EMPTY, filter, block);
    }

    static void request(QueryMode mode, ItemStack stack) {
        request(mode, stack, ContainerFilter.ALL, null);
    }

    static void request(QueryMode mode, ItemStack stack, ContainerFilter filter, Block block) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null || stack.isEmpty()) return;
        ItemStack target = io.github.nutant.rangelens.network.StoredItem.single(stack);
        if (mc.screen != null) mc.screen.onClose();
        if (mc.screen != null) mc.setScreen(null);
        Highlights.clear();
        send(mode, target, filter, block);
    }

    private static void send(QueryMode mode, ItemStack stack, ContainerFilter filter, Block block) {
        level = Minecraft.getInstance().level;
        pending = mode;
        LensNetwork.send(new Request(++sequence, mode, RadiusSettings.radius(), filter, block, stack));
    }

    /** Called by the network channel on the client thread. */
    public static void receive(Result result) {
        Minecraft mc = Minecraft.getInstance();
        if (sequence != result.id() || pending != result.mode() || level != mc.level) return;
        if (pending == QueryMode.TERMINAL) {
            if (mc.screen instanceof TerminalScreen screen) screen.receive(result);
        } else {
            Highlights.receive(result);
        }
        if (result.last()) pending = null;
    }
}
