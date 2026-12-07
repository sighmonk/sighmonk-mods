package dev.sighmonk.summons.client;

import dev.sighmonk.summons.SummonRosterPayload;
import dev.sighmonk.summons.SummonSetAllRolesPayload;
import dev.sighmonk.summons.SummonSetRolePayload;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;

public final class SummonRosterScreen extends Screen {
    private static final int ROW_HEIGHT = 22;
    private static final int LIST_WIDTH = 300;
    private static final int ROLE_WIDTH = 76;
    private static final int BULK_BUTTON_WIDTH = 92;
    private static final int BULK_BUTTON_HEIGHT = 18;
    private static final int BULK_BUTTON_GAP = 8;
    private static final int BULK_TOP = 30;
    private static final int LIST_TOP = BULK_TOP + BULK_BUTTON_HEIGHT + 6;
    private static final int LIST_BOTTOM_PADDING = 34;
    private static final int SCROLLBAR_WIDTH = 4;
    private static final int SCROLLBAR_GAP = 6;
    private static final int CLOSE_SIZE = 14;
    private static final int DEFEND_COLOR = 0xFF2E7D32;
    private static final int ATTACK_COLOR = 0xFF8E2A2A;

    private List<SummonRosterPayload.Entry> entries = List.of();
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
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        graphics.fill(0, 0, width, height, 0x99000000);
        graphics.drawCenteredString(font, title, width / 2, 16, 0xFFFFFF);
        graphics.drawCenteredString(font,
                Component.translatable("screen.sighmonk_summons.roster.hint"),
                width / 2, height - 24, 0xAAAAAA);
        drawCloseButton(graphics, mouseX, mouseY);
        drawBulkButtons(graphics, mouseX, mouseY);

        if (entries.isEmpty()) {
            graphics.drawCenteredString(font,
                    Component.translatable("screen.sighmonk_summons.roster.empty"),
                    width / 2, height / 2, 0xAAAAAA);
            return;
        }

        int left = listLeft();
        int top = LIST_TOP;
        for (int row = 0; row < visibleRows(); row++) {
            int index = scroll + row;
            if (index >= entries.size()) {
                break;
            }
            SummonRosterPayload.Entry entry = entries.get(index);
            int y = top + row * ROW_HEIGHT;
            boolean hover = mouseX >= left && mouseX <= left + LIST_WIDTH
                    && mouseY >= y && mouseY <= y + ROW_HEIGHT - 2;
            graphics.fill(left, y, left + LIST_WIDTH, y + ROW_HEIGHT - 2, hover ? 0x663A3A3A : 0x44000000);
            graphics.drawString(font, entry.name(), left + 6, y + 3, 0xFFFFFF, false);
            graphics.drawString(font, source(entry.source()), left + 6, y + 12, 0x999999, false);

            boolean defend = "defend".equals(entry.role());
            int roleLeft = left + LIST_WIDTH - ROLE_WIDTH - 4;
            graphics.fill(roleLeft, y + 3, roleLeft + ROLE_WIDTH, y + ROW_HEIGHT - 5,
                    defend ? DEFEND_COLOR : ATTACK_COLOR);
            graphics.drawCenteredString(font,
                    Component.translatable("screen.sighmonk_summons.roster." + (defend ? "defend" : "attack")),
                    roleLeft + ROLE_WIDTH / 2, y + 7, 0xFFFFFF);
        }

        drawScrollbar(graphics);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0 && isOverClose(mouseX, mouseY)) {
            onClose();
            return true;
        }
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
        int left = listLeft();
        int top = LIST_TOP;
        for (int row = 0; row < visibleRows(); row++) {
            int index = scroll + row;
            if (index >= entries.size()) {
                break;
            }
            int y = top + row * ROW_HEIGHT;
            if (mouseX >= left && mouseX <= left + LIST_WIDTH && mouseY >= y && mouseY <= y + ROW_HEIGHT - 2) {
                SummonRosterPayload.Entry entry = entries.get(index);
                String next = "defend".equals(entry.role()) ? "attack" : "defend";
                if (minecraft != null && minecraft.player != null && minecraft.player.connection != null) {
                    minecraft.player.connection.send(new SummonSetRolePayload(entry.id(), next));
                }
                return true;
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
        scroll = Mth.clamp(scroll - (int) Math.signum(scrollY), 0, maxScroll());
        return true;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    private void scrollTo(double mouseY) {
        int travel = scrollbarHeight() - thumbHeight();
        if (travel <= 0) {
            return;
        }
        double offset = Mth.clamp(mouseY - LIST_TOP - thumbHeight() / 2.0D, 0.0D, travel);
        scroll = (int) Math.round(offset / travel * maxScroll());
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
                x + BULK_BUTTON_WIDTH / 2, y + 5, 0xFFFFFF);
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
        graphics.drawCenteredString(font, "X", x + CLOSE_SIZE / 2, y + 3, 0xFFFFFF);
    }

    private boolean isOverClose(double mouseX, double mouseY) {
        return mouseX >= closeX() && mouseX <= closeX() + CLOSE_SIZE
                && mouseY >= closeY() && mouseY <= closeY() + CLOSE_SIZE;
    }

    private int closeX() {
        return width - 8 - CLOSE_SIZE;
    }

    private int closeY() {
        return 8;
    }

    private int listLeft() {
        return width / 2 - LIST_WIDTH / 2;
    }

    private int visibleRows() {
        int available = height - LIST_BOTTOM_PADDING - LIST_TOP;
        return Math.max(1, Math.min(available / ROW_HEIGHT, Math.max(1, entries.size())));
    }

    private int maxScroll() {
        return Math.max(0, entries.size() - visibleRows());
    }

    private int scrollbarX() {
        return listLeft() + LIST_WIDTH + SCROLLBAR_GAP;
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

    private static Component source(String source) {
        return Component.translatable("screen.sighmonk_summons.source." + source);
    }
}
