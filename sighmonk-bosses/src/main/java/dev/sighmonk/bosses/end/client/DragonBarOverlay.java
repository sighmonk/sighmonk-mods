package dev.sighmonk.bosses.end.client;

import dev.sighmonk.bosses.SighmonkBosses;
import dev.sighmonk.bosses.end.DragonPhasePayload;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.LayeredDraw;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;

/**
 * The reborn dragon's own boss bar. It replaces the plain Fiw Bosses bar while the fight is active:
 * four segments lined up with the 100 / 75 / 50 / 25 percent phase thresholds, the active phase's
 * name, the boss display name (which already carries the tier suffix) and the health numbers.
 */
public final class DragonBarOverlay implements LayeredDraw.Layer {
    public static final DragonBarOverlay INSTANCE = new DragonBarOverlay();

    private static final int BAR_WIDTH = 182;
    private static final int BAR_HEIGHT = 5;
    private static final int BAR_Y = 12;
    private static final int BAR_BG = 0x80000000;
    private static final int BAR_FILL = 0xFFB36BFF;
    private static final int SEPARATOR = 0xFF3D0A52;
    private static final int ACTIVE_TINT = 0x55FFD24D;

    private int entityId = -1;
    private int activePhaseIndex;
    private List<DragonPhasePayload.Phase> phases = List.of();

    private DragonBarOverlay() {
    }

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(SighmonkBosses.MOD_ID, path);
    }

    public void update(DragonPhasePayload payload) {
        entityId = payload.entityId();
        activePhaseIndex = payload.activePhaseIndex();
        phases = payload.phases();
    }

    @Override
    public void render(GuiGraphics graphics, DeltaTracker deltaTracker) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null || minecraft.level == null || minecraft.options.hideGui
                || minecraft.player.isSpectator() || entityId < 0 || phases.isEmpty()) {
            return;
        }
        if (!(minecraft.level.getEntity(entityId) instanceof LivingEntity boss) || !boss.isAlive()) {
            entityId = -1;
            return;
        }

        Font font = minecraft.font;
        int centerX = graphics.guiWidth() / 2;
        int x0 = centerX - BAR_WIDTH / 2;

        graphics.drawCenteredString(font, boss.getDisplayName(), centerX, BAR_Y - 9, 0xFFFFFF);

        graphics.fill(x0, BAR_Y, x0 + BAR_WIDTH, BAR_Y + BAR_HEIGHT, BAR_BG);

        int activeLeft = x0 + BAR_WIDTH;
        int activeRight = x0;
        for (int i = 0; i < phases.size(); i++) {
            double top = phases.get(i).startsAt();
            double bottom = i + 1 < phases.size() ? phases.get(i + 1).startsAt() : 0.0D;
            if (i == activePhaseIndex) {
                activeLeft = x0 + (int) (bottom * BAR_WIDTH);
                activeRight = x0 + (int) (top * BAR_WIDTH);
            }
        }
        if (activeRight > activeLeft) {
            graphics.fill(activeLeft, BAR_Y, activeRight, BAR_Y + BAR_HEIGHT, ACTIVE_TINT);
        }

        int fillWidth = (int) (Mth.clamp(boss.getHealth() / boss.getMaxHealth(), 0.0F, 1.0F) * BAR_WIDTH);
        if (fillWidth > 0) {
            graphics.fill(x0, BAR_Y, x0 + fillWidth, BAR_Y + BAR_HEIGHT, BAR_FILL);
        }

        for (int i = 1; i < phases.size(); i++) {
            int separatorX = x0 + (int) (phases.get(i).startsAt() * BAR_WIDTH);
            graphics.fill(separatorX - 1, BAR_Y, separatorX + 1, BAR_Y + BAR_HEIGHT, SEPARATOR);
        }

        DragonPhasePayload.Phase active = phases.get(Math.min(activePhaseIndex, phases.size() - 1));
        Component phaseName = Component.translatable(active.nameKey()).withStyle(ChatFormatting.LIGHT_PURPLE);
        Component health = Component.literal(
                (int) Mth.ceil(boss.getHealth()) + " / " + (int) Mth.ceil(boss.getMaxHealth()));
        graphics.drawCenteredString(font, phaseName.copy().append("  ").append(health), centerX,
                BAR_Y + BAR_HEIGHT + 2, 0xFFFFFF);
    }
}
