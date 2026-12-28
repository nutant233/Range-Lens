package io.github.nutant.rangelens.compat.rei;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.world.item.ItemStack;

import me.shedaniel.math.Point;
import me.shedaniel.rei.api.client.REIRuntime;
import me.shedaniel.rei.api.client.registry.screen.ScreenRegistry;
import me.shedaniel.rei.api.common.entry.EntryStack;

public final class ReiHover {

    private ReiHover() {}

    public static boolean typing() {
        return REIRuntime.getInstance().getSearchTextField() instanceof GuiEventListener field && field.isFocused();
    }

    public static ItemStack hovered(Minecraft mc) {
        var window = mc.getWindow();
        var mouse = new Point(mc.mouseHandler.xpos() * window.getGuiScaledWidth() / window.getScreenWidth(),
                mc.mouseHandler.ypos() * window.getGuiScaledHeight() / window.getScreenHeight());
        var runtime = REIRuntime.getInstance();
        var overlay = runtime.getOverlay().orElse(null);
        if (overlay != null && runtime.isOverlayVisible()) {
            var list = overlay.getEntryList();
            if (list.containsMouse(mouse)) return item(list.getFocusedStack());
            var favorites = overlay.getFavoritesList().orElse(null);
            if (favorites != null && favorites.containsMouse(mouse)) return item(favorites.getFocusedStack());
        }
        return item(ScreenRegistry.getInstance().getFocusedStack(mc.gui.screen(), mouse));
    }

    private static ItemStack item(EntryStack<?> entry) {
        return entry != null && entry.getValue() instanceof ItemStack stack ? stack : ItemStack.EMPTY;
    }
}
