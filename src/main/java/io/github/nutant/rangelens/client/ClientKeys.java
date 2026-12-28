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

import com.mojang.blaze3d.platform.InputConstants;

final class ClientKeys {

    private static final boolean JEI = ModList.get().isLoaded("jei");
    private static final boolean REI = ModList.get().isLoaded("roughlyenoughitems");
    private static final KeyMapping.Category CATEGORY = KeyMapping.Category.register(net.minecraft.resources.Identifier.fromNamespaceAndPath("rangelens", "main"));
    private static final KeyMapping LOCATE = key("locate", InputConstants.KEY_K);
    private static final KeyMapping OPEN = key("open", InputConstants.KEY_O);
    private static final KeyMapping SETTINGS = key("radius", InputConstants.KEY_G);

    private static KeyMapping key(String name, int code) {
        return new KeyMapping("key.rangelens." + name, code, CATEGORY);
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
            if (mc.player != null && mc.gui.screen() == null) mc.gui.setScreen(new RadiusSettings());
        }
    }

    static void keyPressed(ScreenEvent.KeyPressed.Pre event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;
        boolean locate = LOCATE.matches(event.getKeyEvent());
        if (!locate && !OPEN.matches(event.getKeyEvent())) return;
        ItemStack stack = hovered(mc);
        if (stack.isEmpty()) return;
        event.setCanceled(true);
        Client.request(locate ? QueryMode.LOCATE : QueryMode.OPEN, stack);
    }

    private static ItemStack hovered(Minecraft mc) {
        if (mc.gui.screen() != null) {
            if (mc.gui.screen() instanceof RadiusSettings || mc.gui.screen() instanceof TerminalScreen || mc.gui.screen().getFocused() instanceof EditBox box && box.canConsumeInput()) return ItemStack.EMPTY;
            if (JEI && LensJeiPlugin.typing() || REI && ReiHover.typing()) return ItemStack.EMPTY;
            if (mc.gui.screen() instanceof AbstractContainerScreen<?> container) {
                var slot = container.getRawHoveredSlot();
                if (slot != null) {
                    ItemStack stack = slot.getItem();
                    if (!stack.isEmpty()) return stack;
                }
            }
            if (JEI) {
                ItemStack stack = LensJeiPlugin.hovered();
                if (!stack.isEmpty()) return stack;
            }
            if (REI) return ReiHover.hovered(mc);
        }
        return ItemStack.EMPTY;
    }
}
