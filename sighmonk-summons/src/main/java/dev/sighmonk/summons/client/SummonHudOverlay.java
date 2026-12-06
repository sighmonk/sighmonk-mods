package dev.sighmonk.summons.client;

import dev.sighmonk.summons.SummonConfig;
import dev.sighmonk.summons.SummonOrder;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.LayeredDraw;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

public final class SummonHudOverlay implements LayeredDraw.Layer {
    public static final SummonHudOverlay INSTANCE = new SummonHudOverlay();
    private static final int SMART_COLOR = 0xFF4DE0E0;

    private SummonHudOverlay() {
    }

    @Override
    public void render(GuiGraphics graphics, DeltaTracker deltaTracker) {
        Minecraft minecraft = Minecraft.getInstance();
        if (!SummonConfig.SHOW_HUD_INDICATOR.get()
                || minecraft.player == null
                || minecraft.options.hideGui
                || minecraft.player.isSpectator()
                || SummonClientState.summonCount() <= 0) {
            return;
        }

        boolean smart = SummonClientState.smartActive();
        WheelAction action = smart ? null : WheelAction.byId(SummonClientState.activeOrder());
        Component label = smart
                ? Component.translatable("screen.sighmonk_summons.smart")
                : action.label();
        int color = smart ? SMART_COLOR : action.color();
        ItemStack icon = new ItemStack(smart ? net.minecraft.world.item.Items.COMPARATOR : action.icon());

        Font font = minecraft.font;
        int hotbarLeft = graphics.guiWidth() / 2 - 91;
        int iconX = hotbarLeft - 6 - 16 + SummonConfig.HUD_OFFSET_X.get();
        int iconY = graphics.guiHeight() - 19 + SummonConfig.HUD_OFFSET_Y.get();
        int textX = iconX - 4 - font.width(label);

        graphics.renderItem(icon, iconX, iconY);
        graphics.drawString(font, label, textX, iconY + 4, color, true);
    }

    public static int colorFor(String orderId) {
        if ("smart".equals(orderId)) {
            return SMART_COLOR;
        }
        return SummonOrder.byId(orderId)
                .map(SummonOrder::color)
                .orElseGet(() -> WheelAction.byId(orderId).color());
    }
}
