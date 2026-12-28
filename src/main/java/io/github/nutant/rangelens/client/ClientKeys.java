package io.github.nutant.rangelens.client;

import io.github.nutant.rangelens.compat.jei.LensJeiPlugin;
import io.github.nutant.rangelens.compat.rei.ReiHover;
import io.github.nutant.rangelens.network.QueryMode;

import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.item.ItemStack;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.event.ScreenEvent;

import org.lwjgl.glfw.GLFW;

final class ClientKeys {

    private static final boolean EMI = ModList.get().isLoaded("emi");
    private static final boolean JEI = ModList.get().isLoaded("jei");
    private static final boolean REI = ModList.get().isLoaded("roughlyenoughitems");
    private static final KeyMapping LOCATE = key("locate", GLFW.GLFW_KEY_K);
    private static final KeyMapping OPEN = key("open", GLFW.GLFW_KEY_O);
    private static final KeyMapping SETTINGS = key("radius", GLFW.GLFW_KEY_G);

    private static KeyMapping key(String name, int code) {
        return new KeyMapping("key.rangelens." + name, code, "key.categories.rangelens");
    }

    static void register(RegisterKeyMappingsEvent event) {
        event.register(LOCATE);
        event.register(OPEN);
        event.register(SETTINGS);
    }

    static void tick(Minecraft mc) {
        while (LOCATE.consumeClick()) {
            Client.request(QueryMode.LOCATE, hovered(mc));
        }
        while (OPEN.consumeClick()) {
            Client.request(QueryMode.OPEN, hovered(mc));
        }
        while (SETTINGS.consumeClick()) {
            if (mc.player != null && mc.screen == null) mc.setScreen(new RadiusSettings());
        }
    }

    static void keyPressed(ScreenEvent.KeyPressed.Pre event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;
        boolean locate = LOCATE.matches(event.getKeyCode(), event.getScanCode());
        if (!locate && !OPEN.matches(event.getKeyCode(), event.getScanCode())) return;
        ItemStack stack = hovered(mc);
        if (stack.isEmpty()) return;
        event.setCanceled(true);
        Client.request(locate ? QueryMode.LOCATE : QueryMode.OPEN, stack);
    }

    private static ItemStack hovered(Minecraft mc) {
        if (mc.screen != null) {
            if (mc.screen instanceof RadiusSettings || mc.screen instanceof TerminalScreen || mc.screen.getFocused() instanceof EditBox box && box.canConsumeInput()) return ItemStack.EMPTY;
            if (EMI && EmiHover.typing() || JEI && LensJeiPlugin.typing() || REI && ReiHover.typing()) return ItemStack.EMPTY;
            if (mc.screen instanceof AbstractContainerScreen<?> container) {
                var slot = container.getSlotUnderMouse();
                if (slot != null) {
                    ItemStack stack = slot.getItem();
                    if (!stack.isEmpty()) return stack;
                }
            }
            if (EMI) {
                ItemStack stack = EmiHover.stack();
                if (!stack.isEmpty()) return stack;
            }
            if (JEI) {
                ItemStack stack = LensJeiPlugin.hovered();
                if (!stack.isEmpty()) return stack;
            }
            if (REI) return ReiHover.hovered(mc);
        }
        return ItemStack.EMPTY;
    }

    // Keep all references to the optional API in a separately loaded class.
    private static final class EmiHover {

        static boolean typing() {
            return dev.emi.emi.api.EmiApi.isSearchFocused();
        }

        static ItemStack stack() {
            var variants = dev.emi.emi.api.EmiApi.getHoveredStack(true).getStack().getEmiStacks();
            return variants.isEmpty() ? ItemStack.EMPTY : variants.get(0).getItemStack();
        }
    }
}
