package dev.sighmonk.summons.client;

import dev.sighmonk.summons.SummonAutoAssignPayload;
import dev.sighmonk.summons.SummonDetailPayload;
import dev.sighmonk.summons.SummonDetailRequestPayload;
import dev.sighmonk.summons.SummonOrder;
import dev.sighmonk.summons.SummonRestoreModesPayload;
import dev.sighmonk.summons.SummonRosterPayload;
import dev.sighmonk.summons.SummonSetOrderPayload;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import net.minecraft.Util;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.Nullable;
import org.lwjgl.glfw.GLFW;

public final class SummonRosterScreen extends Screen {
    private static final int ROW_HEIGHT = 22;
    private static final int MIN_LIST_WIDTH = 170;
    private static final int MAX_LIST_WIDTH = 300;
    private static final int MIN_DETAIL_WIDTH = 180;
    private static final int MAX_DETAIL_WIDTH = 300;
    private static final int PANE_GAP = 14;
    private static final int MARGIN = 12;
    private static final int MODE_WIDTH = 68;
    private static final int AUTO_BUTTON_WIDTH = 80;
    private static final int RESTORE_BUTTON_WIDTH = 80;
    private static final int HEADER_BUTTON_GAP = 6;
    private static final int AUTO_BUTTON_HEIGHT = 18;
    private static final int AUTO_TOP = 30;
    private static final int LIST_TOP = AUTO_TOP + AUTO_BUTTON_HEIGHT + 6;
    private static final int LIST_BOTTOM_PADDING = 34;
    private static final int SCROLLBAR_WIDTH = 4;
    private static final int SCROLLBAR_GAP = 6;
    private static final int CLOSE_SIZE = 14;
    private static final int SETTINGS_BUTTON_WIDTH = 70;
    private static final int SETTINGS_BUTTON_HEIGHT = 14;
    private static final int SETTINGS_TOP = 9;
    private static final int PANEL_PADDING = 8;
    private static final int MODE_BUTTON_GAP = 4;
    private static final int MODE_BUTTON_HEIGHT = 16;
    private static final int MODE_BLOCK_HEIGHT = MODE_BUTTON_HEIGHT * 2 + MODE_BUTTON_GAP;
    private static final int STAT_BLOCK_HEIGHT = 18;
    private static final int AUTO_COLOR = 0xFF4A5A78;
    private static final int RESTORE_COLOR = 0xFF585058;
    private static final int SELECTED_COLOR = 0x884F6E9B;
    private static final int SELECTED_ACCENT = 0xCC7FA8E0;
    private static final int HOVER_COLOR = 0x663A3A3A;
    private static final int PANEL_COLOR = 0x66000000;
    private static final int TEXT_COLOR = 0xFFFFFF;
    private static final int FAINT_COLOR = 0xCCCCCC;
    private static final int MUTED_COLOR = 0x999999;
    private static final int HEALTH_COLOR = 0xFFB03030;
    private static final SummonOrder[] COUNT_ORDER = {
            SummonOrder.FOLLOW, SummonOrder.AGGRESSIVE, SummonOrder.STAY, SummonOrder.GUARD
    };
    private static final String[] COUNT_LETTERS = {"F", "A", "S", "G"};

    private List<SummonRosterPayload.Entry> entries = List.of();
    private int activeSummons;
    private int maxSummons;
    private @Nullable UUID selectedId;
    private @Nullable SummonDetailPayload detail;
    private int scroll;
    private boolean draggingScrollbar;

    public SummonRosterScreen() {
        super(Component.translatable("screen.sighmonk_summons.roster.title"));
    }

    public SummonRosterScreen(List<SummonRosterPayload.Entry> entries, int activeSummons, int maxSummons) {
        this();
        this.entries = entries;
        this.activeSummons = activeSummons;
        this.maxSummons = maxSummons;
    }

    public void setEntries(List<SummonRosterPayload.Entry> entries, int activeSummons, int maxSummons) {
        this.entries = entries;
        this.activeSummons = activeSummons;
        this.maxSummons = maxSummons;
        this.scroll = Mth.clamp(scroll, 0, maxScroll());
        if (selectedId != null && findEntry(selectedId) == null) {
            clearSelection();
        }
    }

    public void setDetail(SummonDetailPayload payload) {
        if (payload.summonId().equals(selectedId)) {
            this.detail = payload;
        }
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        graphics.fill(0, 0, width, height, 0x99000000);
        graphics.drawCenteredString(font, title, width / 2, 16, TEXT_COLOR);
        graphics.drawCenteredString(font,
                Component.translatable("screen.sighmonk_summons.roster.hint"),
                width / 2, height - 24, 0xAAAAAA);
        drawCloseButton(graphics, mouseX, mouseY);
        drawSettingsButton(graphics, mouseX, mouseY);

        if (entries.isEmpty()) {
            graphics.drawCenteredString(font,
                    Component.translatable("screen.sighmonk_summons.roster.empty"),
                    width / 2, height / 2, 0xAAAAAA);
            return;
        }

        if (listIsShown()) {
            drawModeCounts(graphics);
            drawHeaderButtons(graphics, mouseX, mouseY);
            drawList(graphics, mouseX, mouseY);
        }
        if (detailIsShown()) {
            drawDetail(graphics, mouseX, mouseY);
        }
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0 && isOverClose(mouseX, mouseY)) {
            onClose();
            return true;
        }
        if (button == 0 && isOverSettings(mouseX, mouseY)) {
            if (minecraft != null) {
                minecraft.setScreen(new SummonSettingsScreen(this));
            }
            return true;
        }
        if (listIsShown()) {
            if (button == 0 && isOverRestore(mouseX, mouseY)) {
                sendRestoreModes();
                return true;
            }
            if (button == 0 && isOverAuto(mouseX, mouseY)) {
                sendAutoAssign();
                return true;
            }
            if (button == 0 && maxScroll() > 0
                    && mouseX >= scrollbarX() - 2 && mouseX <= scrollbarX() + SCROLLBAR_WIDTH + 2
                    && mouseY >= LIST_TOP && mouseY <= LIST_TOP + scrollbarHeight()) {
                draggingScrollbar = true;
                scrollTo(mouseY);
                return true;
            }
            SummonRosterPayload.Entry row = entryAt(mouseX, mouseY);
            if (row != null) {
                if (button == 0) {
                    select(row.id());
                    return true;
                }
                if (button == 1) {
                    cycleOrder(row);
                    return true;
                }
            }
        }
        if (detailIsShown() && button == 0) {
            if (!split() && isOverBack(mouseX, mouseY)) {
                clearSelection();
                return true;
            }
            if (selectedId != null) {
                for (SummonOrder order : SummonOrder.values()) {
                    if (isOverModeButton(mouseX, mouseY, order)) {
                        sendOrder(selectedId, order.id());
                        return true;
                    }
                }
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
        if (draggingScrollbar) {
            scrollTo(mouseY);
            return true;
        }
        return super.mouseDragged(mouseX, mouseY, button, dragX, dragY);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        draggingScrollbar = false;
        return super.mouseReleased(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (listIsShown()) {
            scroll = Mth.clamp(scroll - (int) Math.signum(scrollY), 0, maxScroll());
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == GLFW.GLFW_KEY_ESCAPE && selectedId != null) {
            clearSelection();
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    private void drawList(GuiGraphics graphics, int mouseX, int mouseY) {
        int left = listLeft();
        int listWidth = listWidth();
        for (int row = 0; row < visibleRows(); row++) {
            int index = scroll + row;
            if (index >= entries.size()) {
                break;
            }
            SummonRosterPayload.Entry entry = entries.get(index);
            int y = LIST_TOP + row * ROW_HEIGHT;
            boolean selected = entry.id().equals(selectedId);
            boolean hover = !selected && mouseX >= left && mouseX <= left + listWidth
                    && mouseY >= y && mouseY <= y + ROW_HEIGHT - 2;
            graphics.fill(left, y, left + listWidth, y + ROW_HEIGHT - 2,
                    selected ? SELECTED_COLOR : hover ? HOVER_COLOR : 0x44000000);
            if (selected) {
                graphics.fill(left, y, left + 2, y + ROW_HEIGHT - 2, SELECTED_ACCENT);
            }

            int modeLeft = left + listWidth - MODE_WIDTH - 4;
            int textWidth = modeLeft - left - 10;
            graphics.drawString(font, ellipsize(entry.name(), textWidth), left + 6, y + 3, TEXT_COLOR, false);
            graphics.drawString(font, ellipsize(source(entry.source()).getString(), textWidth),
                    left + 6, y + 12, MUTED_COLOR, false);

            graphics.fill(modeLeft, y + 3, modeLeft + MODE_WIDTH, y + ROW_HEIGHT - 5,
                    orderColor(entry.order()));
            graphics.drawCenteredString(font, orderLabel(entry.order()),
                    modeLeft + MODE_WIDTH / 2, y + 7, TEXT_COLOR);
        }
        drawScrollbar(graphics);
    }

    private void drawDetail(GuiGraphics graphics, int mouseX, int mouseY) {
        int left = detailLeft();
        int panelWidth = detailWidth();
        int bottom = LIST_TOP + panelRows() * ROW_HEIGHT - 2;
        graphics.fill(left, LIST_TOP, left + panelWidth, bottom, PANEL_COLOR);

        if (selectedId == null) {
            drawCenteredWrapped(graphics,
                    Component.translatable("screen.sighmonk_summons.roster.select_hint"),
                    left + panelWidth / 2, LIST_TOP + 8, panelWidth - 2 * PANEL_PADDING, MUTED_COLOR);
            return;
        }

        SummonDetailPayload detail = this.detail;
        if (detail == null || !detail.summonId().equals(selectedId)) {
            drawCenteredWrapped(graphics,
                    Component.translatable("screen.sighmonk_summons.roster.loading"),
                    left + panelWidth / 2, LIST_TOP + 8, panelWidth - 2 * PANEL_PADDING, MUTED_COLOR);
            return;
        }

        if (!split()) {
            drawBackButton(graphics, mouseX, mouseY);
        }

        int textLeft = textLeft();
        int textWidth = textWidth();
        int y = LIST_TOP + 4;
        graphics.drawString(font, ellipsize(detail.name(), textWidth), textLeft, y, TEXT_COLOR, false);
        y += 10;
        String meta = source(detail.source()).getString()
                + " - " + orderLabel(currentOrder(detail)).getString();
        graphics.drawString(font, ellipsize(meta, textWidth), textLeft, y, MUTED_COLOR, false);
        y += 12;

        graphics.drawString(font, Component.translatable("screen.sighmonk_summons.roster.health"),
                textLeft, y, FAINT_COLOR, false);
        String health = oneDecimal(detail.health()) + " / " + oneDecimal(detail.maxHealth());
        graphics.drawString(font, health, textLeft + textWidth - font.width(health), y, TEXT_COLOR, false);
        int barTop = y + 10;
        graphics.fill(textLeft, barTop, textLeft + textWidth, barTop + 4, 0x66000000);
        float ratio = detail.maxHealth() <= 0.0F ? 0.0F
                : Mth.clamp(detail.health() / detail.maxHealth(), 0.0F, 1.0F);
        graphics.fill(textLeft, barTop, textLeft + Math.round(textWidth * ratio), barTop + 4, HEALTH_COLOR);
        y = barTop + 8;

        int modesTop = detailModesTop();
        if (y + STAT_BLOCK_HEIGHT <= modesTop) {
            int cellWidth = Math.max(1, (textWidth - 2 * MODE_BUTTON_GAP) / 3);
            int step = cellWidth + MODE_BUTTON_GAP;
            drawStatCell(graphics, textLeft, y,
                    Component.translatable("screen.sighmonk_summons.roster.attack_damage"),
                    detail.hasAttackDamage() ? oneDecimal(detail.attackDamage()) : "-");
            drawStatCell(graphics, textLeft + step, y,
                    Component.translatable("screen.sighmonk_summons.roster.armor"),
                    String.valueOf(Math.round(detail.armor())));
            drawStatCell(graphics, textLeft + 2 * step, y,
                    Component.translatable("screen.sighmonk_summons.roster.movement_speed"),
                    twoDecimals(detail.movementSpeed()));
            y += STAT_BLOCK_HEIGHT + 2;
        }

        int lines = 0;
        for (FormattedCharSequence line : font.split(entityDescription(detail.entityType()), textWidth)) {
            if (lines >= 2 || y + 10 > modesTop) {
                break;
            }
            graphics.drawString(font, line, textLeft, y, MUTED_COLOR, false);
            y += 10;
            lines++;
        }

        drawModeButtons(graphics, mouseX, mouseY, currentOrder(detail));
    }

    private void drawStatCell(GuiGraphics graphics, int left, int top, Component label, String value) {
        graphics.drawString(font, label, left, top, MUTED_COLOR, false);
        graphics.drawString(font, value, left, top + 9, TEXT_COLOR, false);
    }

    private void drawModeButtons(GuiGraphics graphics, int mouseX, int mouseY, String activeOrder) {
        for (SummonOrder order : SummonOrder.values()) {
            int left = modeButtonLeft(order);
            int top = modeButtonTop(order);
            int buttonWidth = modeButtonWidth();
            boolean active = order.id().equals(activeOrder);
            boolean hover = isOverModeButton(mouseX, mouseY, order);
            graphics.fill(left, top, left + buttonWidth, top + MODE_BUTTON_HEIGHT,
                    active ? order.color() : hover ? 0x66202020 : 0x44000000);
            if (!active) {
                graphics.renderOutline(left, top, buttonWidth, MODE_BUTTON_HEIGHT, 0x66AAAAAA);
            }
            graphics.drawCenteredString(font, orderLabel(order.id()),
                    left + buttonWidth / 2, top + 4, active ? TEXT_COLOR : FAINT_COLOR);
        }
    }

    private void drawBackButton(GuiGraphics graphics, int mouseX, int mouseY) {
        int left = detailLeft() + 3;
        int top = LIST_TOP + 3;
        boolean hover = isOverBack(mouseX, mouseY);
        graphics.fill(left, top, left + 10, top + 11, hover ? 0xAA555555 : 0x66000000);
        graphics.drawCenteredString(font, "<", left + 5, top + 2, TEXT_COLOR);
    }

    private void drawScrollbar(GuiGraphics graphics) {
        if (maxScroll() <= 0) {
            return;
        }
        int x = scrollbarX();
        graphics.fill(x, LIST_TOP, x + SCROLLBAR_WIDTH, LIST_TOP + scrollbarHeight(), 0x66000000);
        int thumbY = thumbY();
        graphics.fill(x, thumbY, x + SCROLLBAR_WIDTH, thumbY + thumbHeight(), 0xCCDDDDDD);
    }

    private void drawModeCounts(GuiGraphics graphics) {
        int[] counts = new int[SummonOrder.values().length];
        for (SummonRosterPayload.Entry entry : entries) {
            SummonOrder.byId(entry.order()).ifPresent(order -> counts[order.ordinal()]++);
        }
        int x = MARGIN;
        int y = AUTO_TOP + 5;
        for (int index = 0; index < COUNT_ORDER.length; index++) {
            SummonOrder order = COUNT_ORDER[index];
            String text = COUNT_LETTERS[index] + ": " + counts[order.ordinal()];
            graphics.drawString(font, text, x, y, order.color(), false);
            x += font.width(text) + 8;
        }
        String capacity = Component.translatable(
                "screen.sighmonk_summons.roster.capacity", activeSummons, maxSummons).getString();
        graphics.drawString(font, capacity, x, y, TEXT_COLOR, false);
    }

    private void drawHeaderButtons(GuiGraphics graphics, int mouseX, int mouseY) {
        int x = restoreLeft();
        graphics.fill(x, AUTO_TOP, x + RESTORE_BUTTON_WIDTH, AUTO_TOP + AUTO_BUTTON_HEIGHT, RESTORE_COLOR);
        if (isOverRestore(mouseX, mouseY)) {
            graphics.fill(x, AUTO_TOP, x + RESTORE_BUTTON_WIDTH, AUTO_TOP + AUTO_BUTTON_HEIGHT, 0x44FFFFFF);
        }
        graphics.drawCenteredString(font,
                Component.translatable("screen.sighmonk_summons.roster.restore"),
                x + RESTORE_BUTTON_WIDTH / 2, AUTO_TOP + 5, TEXT_COLOR);

        int autoX = autoLeft();
        graphics.fill(autoX, AUTO_TOP, autoX + AUTO_BUTTON_WIDTH, AUTO_TOP + AUTO_BUTTON_HEIGHT, AUTO_COLOR);
        if (isOverAuto(mouseX, mouseY)) {
            graphics.fill(autoX, AUTO_TOP, autoX + AUTO_BUTTON_WIDTH, AUTO_TOP + AUTO_BUTTON_HEIGHT, 0x44FFFFFF);
        }
        graphics.drawCenteredString(font,
                Component.translatable("screen.sighmonk_summons.roster.auto_assign"),
                autoX + AUTO_BUTTON_WIDTH / 2, AUTO_TOP + 5, TEXT_COLOR);
    }

    private boolean isOverAuto(double mouseX, double mouseY) {
        int x = autoLeft();
        return mouseX >= x && mouseX <= x + AUTO_BUTTON_WIDTH
                && mouseY >= AUTO_TOP && mouseY <= AUTO_TOP + AUTO_BUTTON_HEIGHT;
    }

    private boolean isOverRestore(double mouseX, double mouseY) {
        int x = restoreLeft();
        return mouseX >= x && mouseX <= x + RESTORE_BUTTON_WIDTH
                && mouseY >= AUTO_TOP && mouseY <= AUTO_TOP + AUTO_BUTTON_HEIGHT;
    }

    private int autoLeft() {
        return width - MARGIN - AUTO_BUTTON_WIDTH;
    }

    private int restoreLeft() {
        return autoLeft() - HEADER_BUTTON_GAP - RESTORE_BUTTON_WIDTH;
    }

    private void sendAutoAssign() {
        if (minecraft != null && minecraft.player != null && minecraft.player.connection != null) {
            minecraft.player.connection.send(new SummonAutoAssignPayload());
        }
    }

    private void sendRestoreModes() {
        if (minecraft != null && minecraft.player != null && minecraft.player.connection != null) {
            minecraft.player.connection.send(new SummonRestoreModesPayload());
        }
    }

    private void drawSettingsButton(GuiGraphics graphics, int mouseX, int mouseY) {
        int x = settingsLeft();
        int y = SETTINGS_TOP;
        graphics.fill(x, y, x + SETTINGS_BUTTON_WIDTH, y + SETTINGS_BUTTON_HEIGHT, 0x88000000);
        if (isOverSettings(mouseX, mouseY)) {
            graphics.fill(x, y, x + SETTINGS_BUTTON_WIDTH, y + SETTINGS_BUTTON_HEIGHT, 0x44FFFFFF);
        }
        graphics.drawCenteredString(font,
                Component.translatable("screen.sighmonk_summons.roster.settings"),
                x + SETTINGS_BUTTON_WIDTH / 2, y + 3, TEXT_COLOR);
    }

    private boolean isOverSettings(double mouseX, double mouseY) {
        int x = settingsLeft();
        return mouseX >= x && mouseX <= x + SETTINGS_BUTTON_WIDTH
                && mouseY >= SETTINGS_TOP && mouseY <= SETTINGS_TOP + SETTINGS_BUTTON_HEIGHT;
    }

    private int settingsLeft() {
        return MARGIN;
    }

    private void drawCloseButton(GuiGraphics graphics, int mouseX, int mouseY) {
        int x = closeX();
        int y = closeY();
        boolean hover = isOverClose(mouseX, mouseY);
        graphics.fill(x, y, x + CLOSE_SIZE, y + CLOSE_SIZE, hover ? 0xAA555555 : 0x88000000);
        graphics.drawCenteredString(font, "X", x + CLOSE_SIZE / 2, y + 3, TEXT_COLOR);
    }

    private boolean isOverClose(double mouseX, double mouseY) {
        return mouseX >= closeX() && mouseX <= closeX() + CLOSE_SIZE
                && mouseY >= closeY() && mouseY <= closeY() + CLOSE_SIZE;
    }

    private boolean isOverBack(double mouseX, double mouseY) {
        int left = detailLeft() + 3;
        int top = LIST_TOP + 3;
        return mouseX >= left && mouseX <= left + 10 && mouseY >= top && mouseY <= top + 11;
    }

    private boolean isOverModeButton(double mouseX, double mouseY, SummonOrder order) {
        int left = modeButtonLeft(order);
        int top = modeButtonTop(order);
        return mouseX >= left && mouseX <= left + modeButtonWidth()
                && mouseY >= top && mouseY <= top + MODE_BUTTON_HEIGHT;
    }

    private int modeButtonLeft(SummonOrder order) {
        int column = order.ordinal() % 2;
        return textLeft() + column * (modeButtonWidth() + MODE_BUTTON_GAP);
    }

    private int modeButtonTop(SummonOrder order) {
        int row = order.ordinal() / 2;
        return detailModesTop() + row * (MODE_BUTTON_HEIGHT + MODE_BUTTON_GAP);
    }

    private int closeX() {
        return width - 8 - CLOSE_SIZE;
    }

    private int closeY() {
        return 8;
    }

    private boolean split() {
        return width - 2 * MARGIN >= MIN_LIST_WIDTH + PANE_GAP + MIN_DETAIL_WIDTH;
    }

    private boolean listIsShown() {
        return split() || selectedId == null;
    }

    private boolean detailIsShown() {
        return split() || selectedId != null;
    }

    private int listWidth() {
        int content = width - 2 * MARGIN;
        if (!split()) {
            return Math.min(content, MAX_LIST_WIDTH);
        }
        return Mth.clamp(Math.round(content * 0.44F), MIN_LIST_WIDTH, MAX_LIST_WIDTH);
    }

    private int detailWidth() {
        int content = width - 2 * MARGIN;
        if (!split()) {
            return Math.min(content, MAX_DETAIL_WIDTH);
        }
        return Math.min(content - listWidth() - PANE_GAP, MAX_DETAIL_WIDTH);
    }

    private int listLeft() {
        if (!split()) {
            return width / 2 - listWidth() / 2;
        }
        int group = listWidth() + PANE_GAP + detailWidth();
        return width / 2 - group / 2;
    }

    private int detailLeft() {
        return split() ? listLeft() + listWidth() + PANE_GAP : width / 2 - detailWidth() / 2;
    }

    private int textLeft() {
        return detailLeft() + PANEL_PADDING + (split() ? 0 : 12);
    }

    private int textWidth() {
        return detailWidth() - 2 * PANEL_PADDING - (split() ? 0 : 12);
    }

    private int modeButtonWidth() {
        return Math.max(1, (textWidth() - MODE_BUTTON_GAP) / 2);
    }

    private int detailModesTop() {
        return Math.max(LIST_TOP + 2,
                LIST_TOP + panelRows() * ROW_HEIGHT - 2 - 4 - MODE_BLOCK_HEIGHT);
    }

    private int panelRows() {
        int available = height - LIST_BOTTOM_PADDING - LIST_TOP;
        return Math.max(1, available / ROW_HEIGHT);
    }

    private int visibleRows() {
        return Math.max(1, Math.min(panelRows(), Math.max(1, entries.size())));
    }

    private int maxScroll() {
        return Math.max(0, entries.size() - visibleRows());
    }

    private int scrollbarX() {
        return listLeft() + listWidth() + SCROLLBAR_GAP;
    }

    private int scrollbarHeight() {
        return visibleRows() * ROW_HEIGHT - 2;
    }

    private int thumbHeight() {
        int rows = Math.max(1, entries.size());
        return Math.max(16, Math.round(scrollbarHeight() * (float) visibleRows() / rows));
    }

    private int thumbY() {
        int max = maxScroll();
        if (max <= 0) {
            return LIST_TOP;
        }
        int travel = Math.max(0, scrollbarHeight() - thumbHeight());
        return LIST_TOP + Math.round(travel * (float) scroll / max);
    }

    private void select(UUID summonId) {
        if (summonId.equals(selectedId) && detail != null) {
            return;
        }
        selectedId = summonId;
        detail = null;
        if (minecraft != null && minecraft.player != null && minecraft.player.connection != null) {
            minecraft.player.connection.send(new SummonDetailRequestPayload(summonId));
        }
    }

    private void clearSelection() {
        selectedId = null;
        detail = null;
    }

    private void cycleOrder(SummonRosterPayload.Entry entry) {
        SummonOrder[] orders = SummonOrder.values();
        SummonOrder current = SummonOrder.byId(entry.order()).orElse(SummonOrder.FOLLOW);
        sendOrder(entry.id(), orders[(current.ordinal() + 1) % orders.length].id());
    }

    private void sendOrder(UUID summonId, String order) {
        if (minecraft != null && minecraft.player != null && minecraft.player.connection != null) {
            minecraft.player.connection.send(new SummonSetOrderPayload(summonId, order));
        }
    }

    private @Nullable SummonRosterPayload.Entry entryAt(double mouseX, double mouseY) {
        int left = listLeft();
        int listWidth = listWidth();
        for (int row = 0; row < visibleRows(); row++) {
            int index = scroll + row;
            if (index >= entries.size()) {
                return null;
            }
            int y = LIST_TOP + row * ROW_HEIGHT;
            if (mouseX >= left && mouseX <= left + listWidth
                    && mouseY >= y && mouseY <= y + ROW_HEIGHT - 2) {
                return entries.get(index);
            }
        }
        return null;
    }

    private @Nullable SummonRosterPayload.Entry findEntry(UUID summonId) {
        for (SummonRosterPayload.Entry entry : entries) {
            if (entry.id().equals(summonId)) {
                return entry;
            }
        }
        return null;
    }

    private String currentOrder(SummonDetailPayload detail) {
        SummonRosterPayload.Entry entry = selectedId == null ? null : findEntry(selectedId);
        return entry == null ? detail.order() : entry.order();
    }

    private void scrollTo(double mouseY) {
        int travel = scrollbarHeight() - thumbHeight();
        if (travel <= 0) {
            return;
        }
        double offset = Mth.clamp(mouseY - LIST_TOP - thumbHeight() / 2.0D, 0.0D, travel);
        scroll = (int) Math.round(offset / travel * maxScroll());
    }

    private void drawCenteredWrapped(GuiGraphics graphics, Component text, int centerX, int top,
            int maxWidth, int color) {
        int y = top;
        for (FormattedCharSequence line : font.split(text, maxWidth)) {
            graphics.drawString(font, line, centerX - font.width(line) / 2, y, color, false);
            y += 10;
        }
    }

    private String ellipsize(String text, int maxWidth) {
        if (maxWidth <= 0 || font.width(text) <= maxWidth) {
            return text;
        }
        String dots = "...";
        return font.plainSubstrByWidth(text, Math.max(0, maxWidth - font.width(dots))) + dots;
    }

    private static String oneDecimal(float value) {
        return String.format(Locale.ROOT, "%.1f", value);
    }

    private static String twoDecimals(double value) {
        return String.format(Locale.ROOT, "%.2f", value);
    }

    private static Component entityDescription(String entityType) {
        ResourceLocation id = ResourceLocation.tryParse(entityType);
        if (id == null) {
            return Component.empty();
        }
        return Component.translatable(Util.makeDescriptionId("entity", id));
    }

    private static Component orderLabel(String order) {
        return Component.translatable("screen.sighmonk_summons." + order);
    }

    private static int orderColor(String order) {
        return SummonOrder.byId(order).map(SummonOrder::color).orElse(MUTED_COLOR);
    }

    private static Component source(String source) {
        return Component.translatable("screen.sighmonk_summons.source." + source);
    }
}
