package dev.sighmonk.tokens.client;

import dev.sighmonk.tokens.AllocatePointsPayload;
import dev.sighmonk.tokens.CategoryRow;
import dev.sighmonk.tokens.TokenMenu;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import net.neoforged.neoforge.network.PacketDistributor;

/** Lists eligible Pufferfish categories, lets the player pick an amount and confirms it. */
public final class TokenScreen extends AbstractContainerScreen<TokenMenu> {
    private static final int IMAGE_WIDTH = 300;
    private static final int IMAGE_HEIGHT = 224;

    private static final int ROW_X = 20;
    private static final int ROW_TOP = 32;
    private static final int ROW_WIDTH = 254;
    private static final int ROW_HEIGHT = 20;
    private static final int ROW_GAP = 2;
    private static final int ROW_STEP = ROW_HEIGHT + ROW_GAP;
    private static final int VIEWPORT_HEIGHT = 144;

    private static final int SCROLLBAR_X = 280;
    private static final int SCROLLBAR_WIDTH = 4;
    private static final int SCROLLBAR_MIN_THUMB = 16;

    private static final int SLIDER_WIDTH = 160;
    private static final int CONFIRM_WIDTH = 88;
    private static final int CLOSE_SIZE = 16;

    private static final int OUTLINE = 0xFF000000;
    private static final int BORDER_IDLE = 0xFF5A5A5A;
    private static final int BORDER_HOVER = 0xFFBFBFBF;
    private static final int BORDER_SELECTED = 0xFF9BE59B;
    private static final int BORDER_DISABLED = 0xFF3A3A3A;
    private static final int FILL_IDLE = 0xFF3A3A3A;
    private static final int FILL_HOVER = 0xFF4A4A4A;
    private static final int FILL_SELECTED = 0xFF2C4A2C;
    private static final int FILL_DISABLED = 0xFF242424;
    private static final int TEXT_IDLE = 0xFFE0E0E0;
    private static final int TEXT_SELECTED = 0xFFFFFFFF;
    private static final int TEXT_DISABLED = 0xFF808080;
    private static final int HINT_TEXT = 0xFFD0D0D0;
    private static final int SUBTLE_TEXT = 0xFFAAAAAA;
    private static final int TITLE_TEXT = 0xFFFFFFFF;

    private int selected;
    private double scroll;
    private AmountSlider slider;
    private Button confirm;
    private boolean sliderPressed;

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
        scroll = clampScroll(scroll);

        int bottom = topPos + imageHeight - 30;
        slider = new AmountSlider(leftPos + 20, bottom, SLIDER_WIDTH, ROW_HEIGHT, maxAmount());
        slider.active = selected >= 0;
        // Render-only: a slider in `children` receives every left-button release, and
        // AbstractSliderButton.onRelease plays the click sound wherever the cursor is.
        addRenderableOnly(slider);

        confirm = Button.builder(Component.translatable("screen.sighmonk_tokens.confirm"), b -> confirm())
                .bounds(leftPos + imageWidth - 20 - CONFIRM_WIDTH, bottom, CONFIRM_WIDTH, ROW_HEIGHT)
                .build();
        addRenderableWidget(confirm);
        updateConfirm();

        addRenderableWidget(Button.builder(
                        Component.translatable("screen.sighmonk_tokens.close"), b -> onClose())
                .bounds(leftPos + imageWidth - CLOSE_SIZE - 6, topPos + 6, CLOSE_SIZE, CLOSE_SIZE)
                .build());
    }

    /** Closes the screen once the server confirmed the allocation. */
    public void completeAllocation() {
        onClose();
    }

    // Rows are drawn and hit-tested by hand instead of being widgets: a widget list would
    // either need a rebuild on every selection (which turned one click into two sounds) or
    // lose the clipping that scrolling needs.
    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.drawCenteredString(font, title, imageWidth / 2, 8, TITLE_TEXT);
        graphics.drawCenteredString(font,
                Component.translatable("screen.sighmonk_tokens.hint", menu.heldCount()),
                imageWidth / 2, 20, SUBTLE_TEXT);
        List<CategoryRow> rows = menu.rows();
        if (rows.isEmpty()) {
            graphics.drawCenteredString(font, Component.translatable("screen.sighmonk_tokens.empty"),
                    imageWidth / 2, imageHeight / 2 - 10, SUBTLE_TEXT);
            return;
        }
        graphics.drawString(font, Component.translatable("screen.sighmonk_tokens.amount.hint"),
                ROW_X, imageHeight - 44, HINT_TEXT, false);
        renderRows(graphics, rows, rowAt(mouseX, mouseY));
        renderScrollbar(graphics, rows);
    }

    private void renderRows(GuiGraphics graphics, List<CategoryRow> rows, int hovered) {
        int top = topPos + ROW_TOP;
        graphics.enableScissor(leftPos + ROW_X, top, leftPos + SCROLLBAR_X - 2, top + VIEWPORT_HEIGHT);
        int offset = (int) scroll;
        for (int i = 0; i < rows.size(); i++) {
            int y = ROW_TOP + i * ROW_STEP - offset;
            if (y + ROW_HEIGHT <= ROW_TOP || y >= ROW_TOP + VIEWPORT_HEIGHT) {
                continue;
            }
            drawRow(graphics, rows.get(i), i, y, i == hovered);
        }
        graphics.disableScissor();
    }

    private void drawRow(GuiGraphics graphics, CategoryRow row, int index, int y, boolean hovered) {
        boolean selectable = isSelectable(index);
        boolean isSelected = index == selected;
        int border = !selectable ? BORDER_DISABLED : isSelected ? BORDER_SELECTED : hovered ? BORDER_HOVER : BORDER_IDLE;
        int fill = !selectable ? FILL_DISABLED : isSelected ? FILL_SELECTED : hovered ? FILL_HOVER : FILL_IDLE;
        int color = !selectable ? TEXT_DISABLED : isSelected ? TEXT_SELECTED : TEXT_IDLE;

        graphics.fill(ROW_X, y, ROW_X + ROW_WIDTH, y + ROW_HEIGHT, OUTLINE);
        graphics.fill(ROW_X + 1, y + 1, ROW_X + ROW_WIDTH - 1, y + ROW_HEIGHT - 1, border);
        graphics.fill(ROW_X + 2, y + 2, ROW_X + ROW_WIDTH - 2, y + ROW_HEIGHT - 2, fill);
        graphics.drawString(font, fit(rowLabel(row), ROW_WIDTH - 14), ROW_X + 7, y + 6, color, false);
    }

    private void renderScrollbar(GuiGraphics graphics, List<CategoryRow> rows) {
        int content = contentHeight(rows.size());
        if (content <= VIEWPORT_HEIGHT) {
            return;
        }
        int bottom = ROW_TOP + VIEWPORT_HEIGHT;
        graphics.fill(SCROLLBAR_X, ROW_TOP, SCROLLBAR_X + SCROLLBAR_WIDTH, bottom, 0xFF1C1C1C);
        int thumb = Math.max(SCROLLBAR_MIN_THUMB, VIEWPORT_HEIGHT * VIEWPORT_HEIGHT / content);
        int thumbY = ROW_TOP + (int) ((VIEWPORT_HEIGHT - thumb) * (scroll / maxScroll(rows.size())));
        graphics.fill(SCROLLBAR_X, thumbY, SCROLLBAR_X + SCROLLBAR_WIDTH, thumbY + thumb, 0xFF8A8A8A);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0 && inViewport(mouseX, mouseY)) {
            int index = rowAt(mouseX, mouseY);
            if (index >= 0) {
                select(index);
            }
            return true;
        }
        if (slider != null && slider.active && slider.isMouseOver(mouseX, mouseY)) {
            sliderPressed = true;
            return slider.mouseClicked(mouseX, mouseY, button);
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (maxScroll(menu.rows().size()) > 0 && isOverScreen(mouseX, mouseY)) {
            scroll = Mth.clamp(scroll - scrollY * ROW_STEP, 0, maxScroll(menu.rows().size()));
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }

    /**
     * {@link AbstractContainerScreen#mouseDragged} consumes every drag and never forwards it,
     * so the slider gets the drags that started on it.
     */
    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
        if (sliderPressed && slider != null) {
            return slider.mouseDragged(mouseX, mouseY, button, dragX, dragY);
        }
        return super.mouseDragged(mouseX, mouseY, button, dragX, dragY);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        boolean pressed = sliderPressed;
        sliderPressed = false;
        if (pressed && slider != null) {
            slider.mouseReleased(mouseX, mouseY, button);
            return true;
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

    private void select(int index) {
        if (!isSelectable(index) || index == selected) {
            return;
        }
        selected = index;
        Minecraft.getInstance().getSoundManager()
                .play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F));
        if (slider != null) {
            slider.setMax(maxAmount());
        }
        updateConfirm();
    }

    private void updateConfirm() {
        if (confirm != null) {
            confirm.active = selected >= 0 && menu.heldCount() > 0;
        }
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
                && menu.heldCount() > 0 && rows.get(index).room() != 0;
    }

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

    private int rowAt(double mouseX, double mouseY) {
        List<CategoryRow> rows = menu.rows();
        if (rows.isEmpty() || !inViewport(mouseX, mouseY)) {
            return -1;
        }
        double localY = mouseY - topPos - ROW_TOP + scroll;
        int index = (int) (localY / ROW_STEP);
        if (index < 0 || index >= rows.size() || localY - index * (double) ROW_STEP >= ROW_HEIGHT) {
            return -1;
        }
        return index;
    }

    private boolean inViewport(double mouseX, double mouseY) {
        double localX = mouseX - leftPos;
        double localY = mouseY - topPos;
        return localX >= ROW_X && localX < SCROLLBAR_X && localY >= ROW_TOP && localY < ROW_TOP + VIEWPORT_HEIGHT;
    }

    private boolean isOverScreen(double mouseX, double mouseY) {
        return mouseX >= leftPos && mouseX < leftPos + imageWidth
                && mouseY >= topPos && mouseY < topPos + imageHeight;
    }

    private static int contentHeight(int rowCount) {
        return rowCount <= 0 ? 0 : rowCount * ROW_STEP - ROW_GAP;
    }

    private static int maxScroll(int rowCount) {
        return Math.max(0, contentHeight(rowCount) - VIEWPORT_HEIGHT);
    }

    private double clampScroll(double value) {
        return Mth.clamp(value, 0, maxScroll(menu.rows().size()));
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
        private int max;

        private AmountSlider(int x, int y, int width, int height, int max) {
            super(x, y, width, height, Component.empty(), 0.0);
            this.max = Math.max(1, max);
            updateMessage();
        }

        private void setMax(int max) {
            this.max = Math.max(1, max);
            this.value = Mth.clamp(this.value, 0.0, 1.0);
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

