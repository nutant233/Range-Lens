package io.github.nutant.rangelens.client;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.neoforged.fml.loading.FMLPaths;

import com.mojang.logging.LogUtils;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static io.github.nutant.rangelens.Lens.MAX_RADIUS;

final class RadiusSettings extends Screen {

    private static final Path CONFIG = FMLPaths.CONFIGDIR.get().resolve("rangelens-radius.txt");

    private static int radius = load();
    private final int maxRadius = MAX_RADIUS.get();
    private int selected = Math.min(radius, maxRadius);

    RadiusSettings() {
        super(Component.translatable("key.rangelens.radius"));
    }

    static int radius() {
        return Math.min(radius, MAX_RADIUS.get());
    }

    private static int load() {
        if (Files.isRegularFile(CONFIG)) {
            try {
                return Math.max(1, Integer.parseInt(Files.readString(CONFIG).trim()));
            } catch (IOException | NumberFormatException e) {
                LogUtils.getLogger().warn("Cannot read Range Lens radius", e);
            }
        }
        return MAX_RADIUS.getDefault();
    }

    @Override
    protected void init() {
        int x = width / 2 - 110, y = height / 2 - 10;
        addRenderableWidget(new AbstractSliderButton(x, y, 220, 20, label(), maxRadius == 1 ? 0 : (selected - 1.0) / (maxRadius - 1)) {

            @Override
            protected void updateMessage() {
                setMessage(label());
            }

            @Override
            protected void applyValue() {
                selected = 1 + (int) Math.round(value * (maxRadius - 1));
            }
        }).active = maxRadius > 1;
        addRenderableWidget(Button.builder(CommonComponents.GUI_DONE, button -> {
            save(selected);
            onClose();
        }).bounds(x, y + 28, 220, 20).build());
    }

    static void save(int selected) {
        radius = selected;
        try {
            Files.writeString(CONFIG, Integer.toString(radius));
        } catch (IOException e) {
            LogUtils.getLogger().warn("Cannot save Range Lens radius", e);
        }
    }

    private Component label() {
        return Component.translatable("screen.rangelens.radius", selected);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics, mouseX, mouseY, partialTick);
        graphics.drawCenteredString(font, title, width / 2, height / 2 - 34, 0xffffff);
        super.render(graphics, mouseX, mouseY, partialTick);
    }
}
