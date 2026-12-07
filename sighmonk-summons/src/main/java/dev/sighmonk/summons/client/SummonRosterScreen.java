package dev.sighmonk.summons.client;

import dev.sighmonk.summons.SummonDetailPayload;
import dev.sighmonk.summons.SummonDetailRequestPayload;
import dev.sighmonk.summons.SummonRosterPayload;
import dev.sighmonk.summons.SummonSetAllRolesPayload;
import dev.sighmonk.summons.SummonSetRolePayload;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.Util;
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
    private static final int ROLE_WIDTH = 68;
    private static final int BULK_BUTTON_WIDTH = 92;
    private static final int BULK_BUTTON_HEIGHT = 18;
    private static final int BULK_BUTTON_GAP = 8;
    private static final int BULK_TOP = 30;
    private static final int LIST_TOP = BULK_TOP + BULK_BUTTON_HEIGHT + 6;
    private static final int LIST_BOTTOM_PADDING = 34;
    private static final int SCROLLBAR_WIDTH = 4;
    private static final int SCROLLBAR_GAP = 6;
    private static final int CLOSE_SIZE = 14;
    private static final int PANEL_PADDING = 8;
    private static final int ROLE_BUTTON_GAP = 6;
    private static final int ROLE_BUTTON_HEIGHT = 16;
    private static final int STAT_BLOCK_HEIGHT = 18;
    private static final int DEFEND_COLOR = 0xFF2E7D32;
    private static final int ATTACK_COLOR = 0xFF8E2A2A;
    private static final int SELECTED_COLOR = 0x884F6E9B;
    private static final int SELECTED_ACCENT = 0xCC7FA8E0;
    private static final int HOVER_COLOR = 0x663A3A3A;
    private static final int PANEL_COLOR = 0x66000000;
    private static final int TEXT_COLOR = 0xFFFFFF;
    private static final int FAINT_COLOR = 0xCCCCCC;
    private static final int MUTED_COLOR = 0x999999;
    private static final int HEALTH_COLOR = 0xFFB03030;

    private List<SummonRosterPayload.Entry> entries = List.of();
    private @Nullable UUID selectedId;
    private @Nullable SummonDetailPayload detail;
    private int scroll;
    private boolean draggingScrollbar;

    public SummonRosterScreen() {
        super(Component.translatable("screen.sighmonk_summons.roster.title"));
    }

    public SummonRosterScreen(List<SummonRosterPayload.Entry> entries) {
        this();
        this.entries = entries;
    }

    public void setEntries(List<SummonRosterPayload.Entry> entries) {
        this.entries = entries;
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

        if (entries.isEmpty()) {
            graphics.drawCenteredString(font,
                    Component.translatable("screen.sighmonk_summons.roster.empty"),
                    width / 2, height / 2, 0xAAAAAA);
            return;
        }

        if (listIsShown()) {
            drawBulkButtons(graphics, mouseX, mouseY);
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
        if (listIsShown()) {
            if (button == 0) {
                for (int index = 0; index < 2; index++) {
                    if (isOverBulk(mouseX, mouseY, index)) {
                        sendBulkRole(index == 0 ? "defend" : "attack");
                        return true;
                    }
                }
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
                    toggleRole(row);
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
                for (int index = 0; index < 2; index++) {
                    if (isOverRoleButton(mouseX, mouseY, index)) {
                        sendRole(selectedId, index == 0 ? "defend" : "attack");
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

            int roleLeft = left + listWidth - ROLE_WIDTH - 4;
            int textWidth = roleLeft - left - 10;
            graphics.drawString(font, ellipsize(entry.name(), textWidth), left + 6, y + 3, TEXT_COLOR, false);
            graphics.drawString(font, ellipsize(source(entry.source()).getString(), textWidth),
                    left + 6, y + 12, MUTED_COLOR, false);

            graphics.fill(roleLeft, y + 3, roleLeft + ROLE_WIDTH, y + ROW_HEIGHT - 5, roleColor(entry.role()));
            graphics.drawCenteredString(font, roleLabel(entry.role()),
                    roleLeft + ROLE_WIDTH / 2, y + 7, TEXT_COLOR);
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
                + " - " + Component.translatable("screen.sighmonk_summons." + detail.order()).getString()
                + " - " + roleLabel(currentRole(detail)).getString();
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

        int roleTop = detailRoleTop();
        if (y + STAT_BLOCK_HEIGHT <= roleTop) {
            int cellWidth = Math.max(1, (textWidth - 2 * ROLE_BUTTON_GAP) / 3);
            int step = cellWidth + ROLE_BUTTON_GAP;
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
            if (lines >= 2 || y + 10 > roleTop) {
                break;
            }
            graphics.drawString(font, line, textLeft, y, MUTED_COLOR, false);
            y += 10;
            lines++;
        }

        drawRoleButtons(graphics, mouseX, mouseY, currentRole(detail));
    }

    private void drawStatCell(GuiGraphics graphics, int left, int top, Component label, String value) {
        graphics.drawString(font, label, left, top, MUTED_COLOR, false);
        graphics.drawString(font, value, left, top + 9, TEXT_COLOR, false);
    }

    private void drawRoleButtons(GuiGraphics graphics, int mouseX, int mouseY, String activeRole) {
        int buttonWidth = roleButtonWidth();
        int top = detailRoleTop();
        drawRoleButton(graphics, mouseX, mouseY, 0, buttonWidth, top, "defend", DEFEND_COLOR, activeRole);
        drawRoleButton(graphics, mouseX, mouseY, 1, buttonWidth, top, "attack", ATTACK_COLOR, activeRole);
    }

    private void drawRoleButton(GuiGraphics graphics, int mouseX, int mouseY, int index, int buttonWidth,
            int top, String role, int color, String activeRole) {
        int left = textLeft() + index * (buttonWidth + ROLE_BUTTON_GAP);
        boolean active = role.equals(activeRole);
        boolean hover = isOverRoleButton(mouseX, mouseY, index);
        graphics.fill(left, top, left + buttonWidth, top + ROLE_BUTTON_HEIGHT,
                active ? color : hover ? 0x66202020 : 0x44000000);
        if (!active) {
            graphics.renderOutline(left, top, buttonWidth, ROLE_BUTTON_HEIGHT, 0x66AAAAAA);
        }
        graphics.drawCenteredString(font, roleLabel(role),
                left + buttonWidth / 2, top + 4, active ? TEXT_COLOR : FAINT_COLOR);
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

    private void drawBulkButtons(GuiGraphics graphics, int mouseX, int mouseY) {
        drawBulkButton(graphics, mouseX, mouseY, 0, "defend", DEFEND_COLOR);
        drawBulkButton(graphics, mouseX, mouseY, 1, "attack", ATTACK_COLOR);
    }

    private void drawBulkButton(GuiGraphics graphics, int mouseX, int mouseY, int index,
            String role, int color) {
        int x = bulkLeft(index);
        int y = BULK_TOP;
        graphics.fill(x, y, x + BULK_BUTTON_WIDTH, y + BULK_BUTTON_HEIGHT, color);
        if (isOverBulk(mouseX, mouseY, index)) {
            graphics.fill(x, y, x + BULK_BUTTON_WIDTH, y + BULK_BUTTON_HEIGHT, 0x44FFFFFF);
        }
        graphics.drawCenteredString(font,
                Component.translatable("screen.sighmonk_summons.roster.all_" + role),
                x + BULK_BUTTON_WIDTH / 2, y + 5, TEXT_COLOR);
    }

    private boolean isOverBulk(double mouseX, double mouseY, int index) {
        int x = bulkLeft(index);
        return mouseX >= x && mouseX <= x + BULK_BUTTON_WIDTH
                && mouseY >= BULK_TOP && mouseY <= BULK_TOP + BULK_BUTTON_HEIGHT;
    }

    private int bulkLeft(int index) {
        int total = BULK_BUTTON_WIDTH * 2 + BULK_BUTTON_GAP;
        return width / 2 - total / 2 + index * (BULK_BUTTON_WIDTH + BULK_BUTTON_GAP);
    }

    private void sendBulkRole(String role) {
        if (minecraft != null && minecraft.player != null && minecraft.player.connection != null) {
            minecraft.player.connection.send(new SummonSetAllRolesPayload(role));
        }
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

    private boolean isOverRoleButton(double mouseX, double mouseY, int index) {
        int buttonWidth = roleButtonWidth();
        int left = textLeft() + index * (buttonWidth + ROLE_BUTTON_GAP);
        int top = detailRoleTop();
        return mouseX >= left && mouseX <= left + buttonWidth
                && mouseY >= top && mouseY <= top + ROLE_BUTTON_HEIGHT;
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

    private int roleButtonWidth() {
        return Math.max(1, (textWidth() - ROLE_BUTTON_GAP) / 2);
    }

    private int detailRoleTop() {
        return LIST_TOP + panelRows() * ROW_HEIGHT - 2 - 4 - ROLE_BUTTON_HEIGHT;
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

    private void toggleRole(SummonRosterPayload.Entry entry) {
        sendRole(entry.id(), "defend".equals(entry.role()) ? "attack" : "defend");
    }

    private void sendRole(UUID summonId, String role) {
        if (minecraft != null && minecraft.player != null && minecraft.player.connection != null) {
            minecraft.player.connection.send(new SummonSetRolePayload(summonId, role));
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

    private String currentRole(SummonDetailPayload detail) {
        SummonRosterPayload.Entry entry = selectedId == null ? null : findEntry(selectedId);
        return entry == null ? detail.role() : entry.role();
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

    private static Component roleLabel(String role) {
        return Component.translatable("screen.sighmonk_summons.roster." + role);
    }

    private static int roleColor(String role) {
        return "defend".equals(role) ? DEFEND_COLOR : ATTACK_COLOR;
    }

    private static Component source(String source) {
        return Component.translatable("screen.sighmonk_summons.source." + source);
    }
}
