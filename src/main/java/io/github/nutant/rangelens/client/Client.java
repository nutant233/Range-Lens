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
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;
import net.neoforged.neoforge.common.NeoForge;

public final class Client {

    private static final Component SEARCHING = Component.translatable("screen.rangelens.loading");
    private static int sequence;
    private static QueryMode pending;
    private static ClientLevel level;

    private Client() {}

    public static void init(IEventBus modBus) {
        modBus.addListener(ClientKeys::register);
        modBus.addListener(Client::registerOverlays);
        IEventBus bus = NeoForge.EVENT_BUS;
        bus.addListener(ClientKeys::keyPressed);
        bus.addListener(Highlights::render);
        bus.addListener(Client::tick);
        bus.addListener(Client::logout);
    }

    private static void registerOverlays(RegisterGuiLayersEvent event) {
        event.registerAbove(VanillaGuiLayers.OVERLAY_MESSAGE, net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("rangelens", "searching"), (graphics, partialTick) -> {
            if (pending == null) return;
            Minecraft mc = Minecraft.getInstance();
            var gui = mc.gui;
            int width = graphics.guiWidth(), height = graphics.guiHeight();
            if (mc.options.hideGui || mc.screen instanceof TerminalScreen) return;
            // Leave one line above Forge's action bar, including extra health rows.
            int actionBar = Math.max(68, Math.max(gui.leftHeight, gui.rightHeight) + 9);
            graphics.drawCenteredString(mc.font, SEARCHING, width / 2, height - actionBar - 16, 0x55FFFF);
        });
    }

    private static void tick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (level != mc.level) {
            clear();
            level = mc.level;
        }
        ClientKeys.tick(mc);
        Highlights.expire();
    }

    private static void logout(ClientPlayerNetworkEvent.LoggingOut event) {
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
        send(QueryMode.TERMINAL, null, filter, block);
    }

    static void request(QueryMode mode, ItemStack stack) {
        request(mode, stack, ContainerFilter.ALL, null);
    }

    static void request(QueryMode mode, ItemStack stack, ContainerFilter filter, Block block) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null || stack.isEmpty()) return;
        ItemStack target = stack.copyWithCount(1);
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
