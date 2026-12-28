package io.github.nutant.rangelens.client;

import io.github.nutant.rangelens.Lens;
import io.github.nutant.rangelens.TerminalItem;
import io.github.nutant.rangelens.network.ContainerFilter;
import io.github.nutant.rangelens.network.QueryMode;
import io.github.nutant.rangelens.network.Result;

import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;

import com.mojang.blaze3d.vertex.PoseStack;
import org.lwjgl.glfw.GLFW;

import java.util.Locale;

final class TerminalScreen extends Screen {

    private static final int CELL = 18;
    private static final Component ACTIONS = text("actions");
    private static final Component RESIZE = text("resize");
    private static final Component PICK = text("pick_block");
    private static final Component RADIUS = text("radius_label");
    private static final Component SEARCH = text("search");
    private static final Component SYNTAX = text("syntax");
    private static final ContainerFilter[] FILTERS = ContainerFilter.values();
    private static final ItemStack[] ICONS = {
            new ItemStack(TerminalItem.TERMINAL.get()), new ItemStack(Items.CHEST), new ItemStack(Items.BARREL),
            new ItemStack(Items.SHULKER_BOX), new ItemStack(Items.HOPPER), new ItemStack(Items.FURNACE)
    };
    private static int preferredColumns = 10, preferredRows = 7;
    private static boolean dark, byName, ascending;

    private final TerminalState state = new TerminalState();
    private final Component[] labels = new Component[FILTERS.length];
    private ContainerFilter filter = ContainerFilter.ALL;
    private ItemStack sample = ItemStack.EMPTY;
    private boolean picking;
    private EditBox search, radius;
    private int tabStep;
    private final int maxRadius = Lens.MAX_RADIUS.get();
    private Button sort;
    private String query = "";
    private int left, top, cols, rows, gridWidth, gridHeight, row, maxRow;
    private int dragOffset = -1;
    private boolean resizing;
    private Component footer;

    TerminalScreen() {
        super(text("terminal"));
        for (var type : FILTERS) labels[type.ordinal()] = text("filter." + type.name().toLowerCase(Locale.ROOT));
        state.sort(byName, ascending);
    }

    private static Component text(String key) {
        return new net.minecraft.network.chat.TranslatableComponent("screen.rangelens." + key);
    }

    @Override
    protected void init() {
        cols = Mth.clamp(preferredColumns, 9, Math.max(9, (width - 60) / CELL));
        rows = Mth.clamp(preferredRows, 5, Math.max(5, (height - 76) / CELL));
        tabStep = rows == 5 ? 22 : 24;
        gridWidth = cols * CELL;
        gridHeight = rows * CELL;
        left = (width - gridWidth + 10) / 2;
        top = (height - gridHeight + 24) / 2;
        int right = left + gridWidth + 14;
        sort = button(right - 91, 28, "", "sort", b -> {
            if (ascending == byName) byName = !byName;
            else ascending = !ascending;
            updateSort();
            state.sort(byName, ascending);
            row = 0;
        });
        updateSort();
        button(right - 61, 19, "R", "refresh", b -> reload(filter));
        button(right - 40, 19, dark ? "\u2600" : "\u263e", "theme", b -> {
            dark = !dark;
            b.setMessage(new net.minecraft.network.chat.TextComponent(dark ? "\u2600" : "\u263e"));
        });
        button(right - 19, 19, "\u00d7", "close", b -> onClose());
        search = addRenderableWidget(new EditBox(font, left + 4, top - 15, gridWidth - 5, 12, SEARCH));
        search.setBordered(false);
        search.setMaxLength(96);

        search.setValue(query);
        search.setResponder(value -> {
            query = value;
            state.filter(value);
            updateList();
        });
        int bottom = top + gridHeight;
        radius = addRenderableWidget(new EditBox(font, right - 63, bottom + 5, 34, 11, RADIUS));
        radius.setBordered(false);
        radius.setMaxLength(5);
        radius.setFilter(TerminalScreen::digits);
        radius.setValue(Integer.toString(RadiusSettings.radius()));
        var hint = new net.minecraft.network.chat.TranslatableComponent("screen.rangelens.apply_radius", maxRadius);
        addRenderableWidget(new Button(right - 25, bottom + 2, 18, 15, new net.minecraft.network.chat.TextComponent("OK"), b -> applyRadius(), (b, g, x, y) -> renderTooltip(g, hint, x, y)));
        setInitialFocus(search);
        search.setFocus(true);
        updateList();
    }

    private static boolean digits(String value) {
        for (int i = 0; i < value.length(); i++) {
            char c = value.charAt(i);
            if (c < '0' || c > '9') return false;
        }
        return true;
    }

    private void applyRadius() {
        int previous = RadiusSettings.radius();
        int value = radius.getValue().isEmpty() ? previous : Mth.clamp(Integer.parseInt(radius.getValue()), 1, maxRadius);
        radius.setValue(Integer.toString(value));
        if (value != previous) {
            RadiusSettings.save(value);
            reload(filter);
        }
    }

    private Button button(int x, int w, String caption, String hint, Button.OnPress action) {
        return addRenderableWidget(new Button(x, top - 41, w, 18, new net.minecraft.network.chat.TextComponent(caption), action, (b, g, mx, my) -> renderTooltip(g, text(hint), mx, my)));
    }

    private void updateSort() {
        sort.setMessage(new net.minecraft.network.chat.TextComponent((byName ? "A" : "#") + (ascending ? "\u2191" : "\u2193")));
    }

    @Override
    public void tick() {
        search.tick();
        radius.tick();
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    private Block selectedBlock() {
        return filter == ContainerFilter.CUSTOM ? ((BlockItem) sample.getItem()).getBlock() : null;
    }

    private void reload(ContainerFilter type) {
        picking = false;
        filter = type;
        state.clear();
        updateList();
        Client.refresh(type, selectedBlock());
    }

    void receive(Result result) {
        state.receive(result);
        if (result.last()) updateList();
    }

    private void updateList() {
        maxRow = Math.max(0, (state.size() + cols - 1) / cols - rows);
        row = 0;
        footer = !state.complete() ? text("loading") : state.size() == 0 ? text("empty") :
                new net.minecraft.network.chat.TranslatableComponent("screen.rangelens.summary", state.size());
    }

    private TerminalState.Entry hovered(double x, double y) {
        if (x < left || x >= left + gridWidth || y < top || y >= top + gridHeight) return null;
        int index = (row + (int) (y - top) / CELL) * cols + (int) (x - left) / CELL;
        return index < state.size() ? state.at(index) : null;
    }

    private int tabAt(double x, double y) {
        if (x < left - 30 || x >= left - 8 || y < top - 44) return -1;
        int dy = (int) (y - top + 44);
        return dy / tabStep < FILTERS.length && dy % tabStep < 22 ? dy / tabStep : -1;
    }

    private int inventoryLeft() {
        return left + (gridWidth + 14 - 9 * CELL) / 2;
    }

    private int inventoryTop() {
        return top + (gridHeight - 5 * CELL) / 2 + CELL;
    }

    private ItemStack inventoryStack(int cell) {
        return minecraft.player.getInventory().getItem((cell + 9) % 36);
    }

    private ItemStack inventoryAt(double x, double y) {
        double dx = x - inventoryLeft(), dy = y - inventoryTop();
        if (dx < 0 || dy < 0 || dx >= 9 * CELL || dy >= 4 * CELL) return ItemStack.EMPTY;
        return inventoryStack((int) dy / CELL * 9 + (int) dx / CELL);
    }

    private boolean onGrip(double x, double y) {
        return x >= left + gridWidth + 6 && x < left + gridWidth + 20 &&
                y >= top + gridHeight + 3 && y < top + gridHeight + 18;
    }

    private int handleHeight() {
        return Math.max(12, gridHeight * rows / (rows + maxRow));
    }

    private int handleY() {
        return top + (maxRow == 0 ? 0 : row * (gridHeight - handleHeight()) / maxRow);
    }

    private void scrollTo(double y) {
        row = Mth.clamp((int) Math.round((y - top - dragOffset) * maxRow / (gridHeight - handleHeight())), 0, maxRow);
    }

    @Override
    public boolean mouseClicked(double x, double y, int button) {
        int tab = tabAt(x, y);
        if (tab == ContainerFilter.CUSTOM.ordinal()) {
            if (button == 1) {
                picking = false;
                sample = ItemStack.EMPTY;
                labels[tab] = text("filter.custom");
                if (filter == ContainerFilter.CUSTOM) reload(ContainerFilter.ALL);
            } else if (button == 0) {
                if (!sample.isEmpty() && filter != ContainerFilter.CUSTOM) reload(ContainerFilter.CUSTOM);
                else picking = !picking;
            }
            return true;
        }
        if (button == 0 && tab >= 0) {
            picking = false;
            if (filter != FILTERS[tab]) reload(FILTERS[tab]);
            return true;
        }
        if (picking && y >= top && y < top + gridHeight && x >= left && x < left + gridWidth + 14) {
            var stack = inventoryAt(x, y);
            if (button == 0 && stack.getItem() instanceof BlockItem item) {
                sample = new ItemStack(item);
                labels[ContainerFilter.CUSTOM.ordinal()] = new net.minecraft.network.chat.TranslatableComponent("screen.rangelens.sample", item.getBlock().getName());
                reload(ContainerFilter.CUSTOM);
            } else if (button == 1) {
                picking = false;
            }
            return true;
        }
        picking = false;
        if (button == 0 && radius.isMouseOver(x, y)) {
            setFocused(radius);
            search.setFocus(false);
            radius.setFocus(true);
            radius.moveCursorToEnd();
            radius.setHighlightPos(0);
            return true;
        }
        if (button == 1 && search.isMouseOver(x, y)) {
            search.setValue("");
            setFocused(search);
            radius.setFocus(false);
            search.setFocus(true);
            return true;
        }
        if (button == 0) {
            if (onGrip(x, y)) {
                resizing = true;
                return true;
            }
            if (maxRow > 0 && x >= left + gridWidth + 2 && x < left + gridWidth + 14 && y >= top && y < top + gridHeight) {
                int offset = (int) y - handleY();
                dragOffset = offset >= 0 && offset < handleHeight() ? offset : handleHeight() / 2;
                scrollTo(y);
                return true;
            }
        }
        var entry = hovered(x, y);
        if (entry != null && (button == 0 || button == 1)) {
            Client.request(button == 0 ? QueryMode.LOCATE : QueryMode.OPEN, entry.item.stack(), filter, selectedBlock());
            return true;
        }
        return super.mouseClicked(x, y, button);
    }

    @Override
    public boolean mouseDragged(double x, double y, int button, double dx, double dy) {
        if (resizing) {
            int c = Mth.clamp((int) Math.round((2 * x - width - 36) / CELL), 9, Math.max(9, (width - 60) / CELL));
            int r = Mth.clamp((int) Math.round((2 * y - height - 46) / CELL), 5, Math.max(5, (height - 76) / CELL));
            if (c != cols || r != rows) {
                preferredColumns = c;
                preferredRows = r;
                int first = row * cols;
                init(minecraft, width, height);
                row = Math.min(maxRow, first / cols);
            }
            return true;
        }
        if (dragOffset >= 0) {
            scrollTo(y);
            return true;
        }
        return super.mouseDragged(x, y, button, dx, dy);
    }

    @Override
    public boolean mouseReleased(double x, double y, int button) {
        resizing = false;
        dragOffset = -1;
        return super.mouseReleased(x, y, button);
    }

    @Override
    public boolean mouseScrolled(double x, double y, double delta) {
        if (picking) return true;
        row = Mth.clamp(row - (int) Math.signum(delta), 0, maxRow);
        return true;
    }

    @Override
    public boolean keyPressed(int key, int scan, int modifiers) {
        if (picking) {
            if (key == GLFW.GLFW_KEY_ESCAPE) picking = false;
            return true;
        }
        if (radius.isFocused() && (key == GLFW.GLFW_KEY_ENTER || key == GLFW.GLFW_KEY_KP_ENTER)) {
            applyRadius();
            setFocused(search);
            radius.setFocus(false);
            search.setFocus(true);
            return true;
        }
        if (key == GLFW.GLFW_KEY_PAGE_DOWN || key == GLFW.GLFW_KEY_PAGE_UP) {
            row = Mth.clamp(row + (key == GLFW.GLFW_KEY_PAGE_DOWN ? rows : -rows), 0, maxRow);
            return true;
        }
        if (key == GLFW.GLFW_KEY_F && hasControlDown()) {
            setFocused(search);
            radius.setFocus(false);
            search.setFocus(true);
            search.moveCursorToEnd();
            search.setHighlightPos(0);
            return true;
        }
        return super.keyPressed(key, scan, modifiers);
    }

    private static void bevel(PoseStack g, int x, int y, int w, int h, int fill, boolean raised) {
        int bright = dark ? 0xff677482 : 0xffffffff;
        int shade = dark ? 0xff141920 : 0xff454545;
        fill(g, x, y, x + w, y + h, raised ? shade : bright);
        fill(g, x, y, x + w - 1, y + h - 1, raised ? bright : shade);
        fill(g, x + 1, y + 1, x + w - 1, y + h - 1, fill);
    }

    @Override
    public void render(PoseStack g, int mouseX, int mouseY, float partialTick) {
        renderBackground(g);
        int right = left + gridWidth + 14, bottom = top + gridHeight;
        int panel = dark ? 0xff353f4b : 0xffc6c6c6;
        int ink = dark ? 0xffe2edf4 : 0xff303030;
        int tab = tabAt(mouseX, mouseY);
        for (int i = 0; i < FILTERS.length; i++) {
            int y = top - 44 + i * tabStep;
            boolean active = filter.ordinal() == i;
            bevel(g, left - 30, y, active ? 26 : 22, 22, active ? 0xff66d4c4 : tab == i ? 0xff99bdbd : panel, true);
            if (FILTERS[i] == ContainerFilter.CUSTOM) {
                bevel(g, left - 28, y + 2, CELL, CELL, dark ? 0xff222b34 : 0xff777777, false);
                if (sample.isEmpty()) drawCenteredString(g, font, "+", left - 19, y + 7, 0xff96ffee);
                else itemRenderer.renderAndDecorateItem(sample, left - 27, y + 3);
            } else itemRenderer.renderAndDecorateItem(ICONS[i], left - 27, y + 3);
        }
        fill(g, left - 7, top - 47, right + 7, bottom + 19, 0xff14171b);
        bevel(g, left - 6, top - 46, gridWidth + 26, 64 + gridHeight, panel, true);
        font.draw(g, title, left, top - 36, ink);
        bevel(g, left, top - 21, gridWidth + 14, 18, 0xff222932, false);
        if (search.isFocused()) fill(g, left + 1, top - 5, right - 1, top - 4, 0xff52cfbe);
        if (query.isEmpty()) font.draw(g, SEARCH, left + 9, top - 15, 0xff9baab7);
        font.draw(g, "?", right - 10, top - 16, 0xff90ded6);
        font.draw(g, RADIUS, right - 69 - font.width(RADIUS), bottom + 5, ink);
        bevel(g, right - 66, bottom + 2, 40, 15, 0xff222932, false);
        if (radius.isFocused()) fill(g, right - 65, bottom + 15, right - 27, bottom + 16, 0xff52cfbe);
        if (!picking) {
            bevel(g, right - 12, top, 12, gridHeight, dark ? 0xff202934 : 0xff858585, false);
            bevel(g, right - 11, handleY(), 10, handleHeight(), maxRow > 0 ? panel : dark ? 0xff414a55 : 0xffa7a7a7, true);
        }
        font.draw(g, footer, left, bottom + 5, ink);
        for (int i = 0; i < 3; i++) fill(g, right + 2 - i * 3, bottom + 14, right + 4 - i * 3, bottom + 16 - i * 3, ink);
        if (picking) renderInventory(g, ink);
        else renderGrid(g, mouseX, mouseY);
        super.render(g, mouseX, mouseY, partialTick);
        if (picking) {
            var stack = inventoryAt(mouseX, mouseY);
            if (!stack.isEmpty()) renderTooltip(g, stack, mouseX, mouseY);
            return;
        }
        var entry = hovered(mouseX, mouseY);
        if (entry != null) {
            var lines = getTooltipFromItem(entry.item.stack());
            lines.add(entry.total());
            lines.add(ACTIONS);
            renderComponentTooltip(g, lines, mouseX, mouseY);
        } else if (tab >= 0) renderTooltip(g, labels[tab], mouseX, mouseY);
        else if (onGrip(mouseX, mouseY)) renderTooltip(g, RESIZE, mouseX, mouseY);
        else if (mouseX >= right - 14 && mouseX < right && mouseY >= top - 21 && mouseY < top - 3)
            renderTooltip(g, SYNTAX, mouseX, mouseY);
    }

    @Override
    public boolean charTyped(char codePoint, int modifiers) {
        return picking || super.charTyped(codePoint, modifiers);
    }

    private void renderInventory(PoseStack g, int ink) {
        int startX = inventoryLeft(), startY = inventoryTop();
        font.draw(g, PICK, startX, startY - 14, ink);
        for (int i = 0; i < 36; i++) {
            int x = startX + i % 9 * CELL, y = startY + i / 9 * CELL;
            var stack = inventoryStack(i);
            boolean block = stack.getItem() instanceof BlockItem;
            bevel(g, x, y, CELL, CELL, block ? 0xff518d87 : dark ? 0xff222b34 : 0xff8b8b8b, false);
            itemRenderer.renderAndDecorateItem(stack, x + 1, y + 1);
        }
    }

    private void renderGrid(PoseStack g, int mouseX, int mouseY) {
        int first = row * cols;
        for (int i = 0; i < rows * cols; i++) {
            int x = left + i % cols * CELL, y = top + i / cols * CELL;
            bevel(g, x, y, CELL, CELL, dark ? 0xff222b34 : 0xff8b8b8b, false);
            if (first + i >= state.size()) continue;
            var entry = state.at(first + i);
            itemRenderer.renderAndDecorateItem(entry.item.stack(), x + 1, y + 1);
            var pose = g;
            pose.pushPose();
            pose.translate(x + 17, y + 17, 200);
            if (mouseX >= x && mouseX < x + CELL && mouseY >= y && mouseY < y + CELL) fill(g, -16, -16, 0, 0, 0x66ffffff);
            if (entry.item.amount() > 1) {
                String amount = entry.label();
                if (amount.length() > 2) pose.scale(0.75f, 0.75f, 1);
                font.drawShadow(g, amount, -font.width(amount), -font.lineHeight, 0xffffff);
            }
            pose.popPose();
        }
    }
}
