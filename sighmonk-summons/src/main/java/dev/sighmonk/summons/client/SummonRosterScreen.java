package dev.sighmonk.summons.client;

import dev.sighmonk.summons.SummonRosterPayload;
import dev.sighmonk.summons.SummonSetRolePayload;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;

public final class SummonRosterScreen extends Screen {
    private static final int ROW_HEIGHT = 22;
    private static final int MAX_ROWS = 10;
    private static final int LIST_WIDTH = 300;
    private static final int ROLE_WIDTH = 76;
    private static final int DEFEND_COLOR = 0xFF2E7D32;
    private static final int ATTACK_COLOR = 0xFF8E2A2A;

    private List<SummonRosterPayload.Entry> entries = List.of();
    private int scroll;

    public SummonRosterScreen() {
        super(Component.translatable("screen.sighmonk_summons.roster.title"));
    }

    public SummonRosterScreen(List<SummonRosterPayload.Entry> entries) {
        this();
        this.entries = entries;
    }

    public void setEntries(List<SummonRosterPayload.Entry> entries) {
        this.entries = entries;
        this.scroll = Mth.clamp(scroll, 0, Math.max(0, entries.size() - MAX_ROWS));
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        graphics.fill(0, 0, width, height, 0x99000000);
        graphics.drawCenteredString(font, title, width / 2, 16, 0xFFFFFF);
        graphics.drawCenteredString(font,
                Component.translatable("screen.sighmonk_summons.roster.hint"),
                width / 2, height - 24, 0xAAAAAA);

        if (entries.isEmpty()) {
            graphics.drawCenteredString(font,
                    Component.translatable("screen.sighmonk_summons.roster.empty"),
                    width / 2, height / 2, 0xAAAAAA);
            return;
        }

        int left = width / 2 - LIST_WIDTH / 2;
        int top = 40;
        for (int row = 0; row < MAX_ROWS; row++) {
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
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        int left = width / 2 - LIST_WIDTH / 2;
        int top = 40;
        for (int row = 0; row < MAX_ROWS; row++) {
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
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        int max = Math.max(0, entries.size() - MAX_ROWS);
        scroll = Mth.clamp(scroll - (int) Math.signum(scrollY), 0, max);
        return true;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    private static Component source(String source) {
        return Component.translatable("screen.sighmonk_summons.source." + source);
    }
}
