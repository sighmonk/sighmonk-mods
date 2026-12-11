package dev.sighmonk.tokens.client;

import dev.sighmonk.tokens.AllocatePointsPayload;
import dev.sighmonk.tokens.CategoryRow;
import dev.sighmonk.tokens.TokenMenu;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.neoforged.neoforge.network.PacketDistributor;

/** Lists eligible Pufferfish categories, lets the player pick an amount and confirms it. */
public final class TokenScreen extends AbstractContainerScreen<TokenMenu> {
    private static final int IMAGE_WIDTH = 300;
    private static final int IMAGE_HEIGHT = 224;
    private static final int ROW_WIDTH = 132;
    private static final int ROW_HEIGHT = 20;
    private static final int ROW_GAP = 22;
    private static final int ROW_COLUMN_GAP = 8;
    private static final int ROWS_PER_COLUMN = 7;
    private static final int SLIDER_WIDTH = 160;
    private static final int CONFIRM_WIDTH = 88;
    private static final int CLOSE_SIZE = 16;

    private int selected;
    private AmountSlider slider;

    public TokenScreen(TokenMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = IMAGE_WIDTH;
        this.imageHeight = IMAGE_HEIGHT;
        this.selected = firstSelectable();
    }

    @Override
    protected void init() {
        super.init();
        if (!isSelectable(selected)) {
            selected = firstSelectable();
        }
        List<CategoryRow> rows = menu.rows();
        int columns = Math.max(1, (rows.size() + ROWS_PER_COLUMN - 1) / ROWS_PER_COLUMN);
        int totalWidth = columns * ROW_WIDTH + (columns - 1) * ROW_COLUMN_GAP;
        int startX = leftPos + (imageWidth - totalWidth) / 2;
        int startY = topPos + 32;
        for (int i = 0; i < rows.size(); i++) {
            int column = i / ROWS_PER_COLUMN;
            int row = i % ROWS_PER_COLUMN;
            int x = startX + column * (ROW_WIDTH + ROW_COLUMN_GAP);
            int y = startY + row * ROW_GAP;
            int index = i;
            Button button = Button.builder(fit(rowLabel(rows.get(i)), ROW_WIDTH - 8), b -> select(index))
                    .bounds(x, y, ROW_WIDTH, ROW_HEIGHT)
                    .build();
            button.active = isSelectable(i);
            addRenderableWidget(button);
        }

        int bottom = topPos + imageHeight - 30;
        slider = new AmountSlider(leftPos + 20, bottom, SLIDER_WIDTH, ROW_HEIGHT, maxAmount());
        slider.active = selected >= 0;
        addRenderableWidget(slider);

        Button confirm = Button.builder(
                        Component.translatable("screen.sighmonk_tokens.confirm"), b -> confirm())
                .bounds(leftPos + imageWidth - 20 - CONFIRM_WIDTH, bottom, CONFIRM_WIDTH, ROW_HEIGHT)
                .build();
        confirm.active = selected >= 0;
        addRenderableWidget(confirm);

        addRenderableWidget(Button.builder(
                        Component.translatable("screen.sighmonk_tokens.close"), b -> onClose())
                .bounds(leftPos + imageWidth - CLOSE_SIZE - 6, topPos + 6, CLOSE_SIZE, CLOSE_SIZE)
                .build());
    }

    /** Closes the screen once the server confirmed the allocation. */
    public void completeAllocation() {
        onClose();
    }

    /**
     * {@link AbstractContainerScreen#mouseDragged} consumes every drag and never forwards it,
     * so the slider has to see the event before the menu does.
     */
    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
        if (slider != null && slider.mouseDragged(mouseX, mouseY, button, dragX, dragY)) {
            return true;
        }
        return super.mouseDragged(mouseX, mouseY, button, dragX, dragY);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        if (slider != null) {
            slider.mouseReleased(mouseX, mouseY, button);
        }
        return super.mouseReleased(mouseX, mouseY, button);
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        graphics.fill(leftPos, topPos, leftPos + imageWidth, topPos + imageHeight, 0xF0181818);
        graphics.fill(leftPos, topPos, leftPos + imageWidth, topPos + 1, 0xFF4A4A4A);
        graphics.fill(leftPos, topPos + imageHeight - 1, leftPos + imageWidth, topPos + imageHeight, 0xFF2A2A2A);
        graphics.fill(leftPos, topPos, leftPos + 1, topPos + imageHeight, 0xFF4A4A4A);
        graphics.fill(leftPos + imageWidth - 1, topPos, leftPos + imageWidth, topPos + imageHeight, 0xFF2A2A2A);
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.drawCenteredString(font, title, imageWidth / 2, 8, 0xFFFFFF);
        graphics.drawCenteredString(font,
                Component.translatable("screen.sighmonk_tokens.hint", menu.heldCount()),
                imageWidth / 2, 20, 0xAAAAAA);
        if (menu.rows().isEmpty()) {
            graphics.drawCenteredString(font, Component.translatable("screen.sighmonk_tokens.empty"),
                    imageWidth / 2, imageHeight / 2 - 10, 0xAAAAAA);
        } else {
            graphics.drawString(font, Component.translatable("screen.sighmonk_tokens.amount.hint"),
                    20, imageHeight - 44, 0xD0D0D0, false);
        }
    }

    private void select(int index) {
        if (!isSelectable(index)) {
            return;
        }
        selected = index;
        rebuildWidgets();
    }

    private void confirm() {
        List<CategoryRow> rows = menu.rows();
        if (selected < 0 || selected >= rows.size() || slider == null) {
            return;
        }
        CategoryRow row = rows.get(selected);
        int amount = slider.amount();
        int max = maxFor(row);
        if (amount < 1 || amount > max) {
            return;
        }
        PacketDistributor.sendToServer(new AllocatePointsPayload(row.id(), amount));
    }

    private int maxFor(CategoryRow row) {
        int room = row.room();
        if (room < 0) {
            return Math.max(1, menu.heldCount());
        }
        return Math.max(1, Math.min(menu.heldCount(), room));
    }

    private boolean isSelectable(int index) {
        List<CategoryRow> rows = menu.rows();
        return index >= 0 && index < rows.size()
                && menu.heldCount() > 0 && rows.get(index).room() != 0;    }

    private int firstSelectable() {
        List<CategoryRow> rows = menu.rows();
        for (int i = 0; i < rows.size(); i++) {
            if (isSelectable(i)) {
                return i;
            }
        }
        return -1;
    }

    private int maxAmount() {
        List<CategoryRow> rows = menu.rows();
        if (selected < 0 || selected >= rows.size()) {
            return 1;
        }
        return Math.max(1, maxFor(rows.get(selected)));
    }

    private Component rowLabel(CategoryRow row) {
        Component name = categoryName(row.id());
        if (row.isFull()) {
            return Component.translatable("screen.sighmonk_tokens.row.full", name);
        }
        int cap = row.cap();
        if (cap < 0) {
            return Component.translatable("screen.sighmonk_tokens.row.unknown", name, row.pointsLeft());
        }
        return Component.translatable("screen.sighmonk_tokens.row", name, row.pointsLeft(), cap);
    }

    private static Component categoryName(ResourceLocation id) {
        String key = "sighmonk_tokens.category." + id.getNamespace() + "." + id.getPath();
        return Component.translatableWithFallback(key, prettify(id.getPath()));
    }

    private static String prettify(String path) {
        StringBuilder name = new StringBuilder();
        for (String part : path.split("_")) {
            if (part.isEmpty()) {
                continue;
            }
            if (name.length() > 0) {
                name.append(' ');
            }
            name.append(Character.toUpperCase(part.charAt(0))).append(part.substring(1));
        }
        return name.toString();
    }

    private Component fit(Component label, int width) {
        String text = label.getString();
        if (font.width(text) <= width) {
            return label;
        }
        String ellipsis = "…";
        return Component.literal(font.plainSubstrByWidth(text, width - font.width(ellipsis)) + ellipsis);
    }

    private static final class AmountSlider extends AbstractSliderButton {
        private final int max;

        private AmountSlider(int x, int y, int width, int height, int max) {
            super(x, y, width, height, Component.empty(), 0.0);
            this.max = Math.max(1, max);
            updateMessage();
        }

        private int amount() {
            return 1 + (int) Math.round(this.value * (this.max - 1));
        }

        @Override
        protected void updateMessage() {
            setMessage(Component.translatable("screen.sighmonk_tokens.amount", amount(), max));
        }

        @Override
        protected void applyValue() {
        }
    }
}
