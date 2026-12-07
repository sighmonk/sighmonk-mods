package dev.sighmonk.summons.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.sighmonk.summons.SighmonkSummons;
import dev.sighmonk.summons.SummonConfig;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.LayeredDraw;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import org.joml.Matrix4f;

public final class SummonWheelOverlay implements LayeredDraw.Layer {
    public static final SummonWheelOverlay INSTANCE = new SummonWheelOverlay();

    private static final float INNER_RADIUS = 34.0F;
    private static final float ICON_RADIUS = 62.0F;
    private static final float LABEL_RADIUS = 84.0F;
    private static final float OUTER_RADIUS = 98.0F;
    private static final float RING_WIDTH = 3.0F;
    private static final double TWO_PI = Math.PI * 2.0D;

    private boolean active;
    private boolean wasDown;
    private int selection;

    private SummonWheelOverlay() {
    }

    public boolean isActive() {
        return active;
    }

    public void handleKey(Minecraft minecraft) {
        if (minecraft.player == null) {
            wasDown = false;
            close(minecraft, false);
            return;
        }
        if (minecraft.screen != null) {
            close(minecraft, false);
            wasDown = false;
            return;
        }
        if (SummonClientEvents.ROSTER_KEY.isDown()) {
            close(minecraft, false);
            wasDown = true;
            return;
        }
        boolean down = SummonClientEvents.ORDERS_KEY.isDown();
        if (down && !wasDown) {
            open(minecraft);
        } else if (!down && wasDown) {
            close(minecraft, true);
        }
        wasDown = down;
        if (active && minecraft.mouseHandler.isMouseGrabbed()) {
            close(minecraft, false);
        }
    }

    private void open(Minecraft minecraft) {
        if (active) {
            return;
        }
        if (!SummonClientState.hasControlItem()) {
            if (minecraft.player != null) {
                minecraft.player.displayClientMessage(
                        Component.translatable("message.sighmonk_summons.bracelet_required"), true);
            }
            return;
        }
        active = true;
        selection = WheelAction.byId(SummonClientState.activeOrder()).ordinal();
        minecraft.mouseHandler.releaseMouse();
    }

    private void close(Minecraft minecraft, boolean execute) {
        if (!active) {
            return;
        }
        active = false;
        WheelAction action = WheelAction.values()[selection];
        if (execute && minecraft.player != null && minecraft.player.connection != null
                && !action.isCoolingDown() && !action.isLocked()) {
            if (action.isRoster()) {
                SummonClientRoster.open();
            } else {
                minecraft.player.connection.sendCommand(action.command());
            }
        }
        if (minecraft.screen == null) {
            minecraft.mouseHandler.grabMouse();
        }
    }

    @Override
    public void render(GuiGraphics graphics, DeltaTracker deltaTracker) {
        if (!active) {
            return;
        }
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null || minecraft.screen != null || minecraft.mouseHandler.isMouseGrabbed()
                || minecraft.options.hideGui || minecraft.player.isSpectator()) {
            close(minecraft, false);
            return;
        }
        updateSelection(minecraft);
        drawWheel(graphics, minecraft);
    }

    private void updateSelection(Minecraft minecraft) {
        double screenWidth = minecraft.getWindow().getScreenWidth();
        double screenHeight = minecraft.getWindow().getScreenHeight();
        double centerX = screenWidth * 0.5D;
        double centerY = screenHeight * 0.5D;
        double dx = minecraft.mouseHandler.xpos() - centerX;
        double dy = minecraft.mouseHandler.ypos() - centerY;

        WheelAction[] actions = WheelAction.values();
        double step = TWO_PI / actions.length;
        double normalized = (Math.atan2(dy, dx) + Math.PI * 0.5D) % TWO_PI;
        if (normalized < 0.0D) {
            normalized += TWO_PI;
        }
        int index = (int) Math.floor(((normalized + step * 0.5D) % TWO_PI) / step);
        index = Mth.clamp(index, 0, actions.length - 1);

        double guiScale = minecraft.getWindow().getGuiScale();
        double deadZone = INNER_RADIUS * guiScale;
        if (dx * dx + dy * dy < deadZone * deadZone) {
            index = selection;
        }
        selection = index;
    }

    private void drawWheel(GuiGraphics graphics, Minecraft minecraft) {
        int centerX = graphics.guiWidth() / 2;
        int centerY = graphics.guiHeight() / 2;
        WheelAction[] actions = WheelAction.values();
        float step = (float) (TWO_PI / actions.length);
        Font font = minecraft.font;

        drawSectors(graphics, centerX, centerY, step, actions);
        drawRingAndDividers(graphics, centerX, centerY, step, actions);
        drawInnerDisc(graphics, centerX, centerY);
        drawIconsAndLabels(graphics, font, centerX, centerY, step, actions);
        drawDescription(graphics, font, actions[selection]);
    }

    private void drawSectors(GuiGraphics graphics, int centerX, int centerY, float step,
            WheelAction[] actions) {
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        VertexConsumer consumer = graphics.bufferSource().getBuffer(RenderType.gui());
        Matrix4f matrix = graphics.pose().last().pose();
        for (int i = 0; i < actions.length; i++) {
            float start = (float) (-Math.PI * 0.5D + (i - 0.5D) * step);
            float end = start + step;
            WheelAction action = actions[i];
            if (action.isCoolingDown() || action.isLocked()) {
                addTriangle(consumer, matrix, centerX, centerY, start, end, OUTER_RADIUS,
                        0.10F, 0.10F, 0.10F, 0.62F);
                continue;
            }
            int color = action.color();
            float alpha = i == selection ? 0.85F : 0.42F;
            addTriangle(consumer, matrix, centerX, centerY, start, end, OUTER_RADIUS,
                    red(color), green(color), blue(color), alpha);
        }
        graphics.flush();
    }

    private void drawRingAndDividers(GuiGraphics graphics, int centerX, int centerY, float step,
            WheelAction[] actions) {
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        VertexConsumer consumer = graphics.bufferSource().getBuffer(RenderType.gui());
        Matrix4f matrix = graphics.pose().last().pose();
        for (int i = 0; i < actions.length; i++) {
            float start = (float) (-Math.PI * 0.5D + (i - 0.5D) * step);
            WheelAction action = actions[i];
            if (action.isCoolingDown() || action.isLocked()) {
                addBand(consumer, matrix, centerX, centerY, start, start + step,
                        OUTER_RADIUS, OUTER_RADIUS + RING_WIDTH, 0.45F, 0.45F, 0.45F, 0.6F);
                continue;
            }
            int color = action.color();
            addBand(consumer, matrix, centerX, centerY, start, start + step,
                    OUTER_RADIUS, OUTER_RADIUS + RING_WIDTH,
                    red(color), green(color), blue(color), i == selection ? 0.95F : 0.7F);
        }
        for (int i = 0; i < actions.length; i++) {
            float angle = (float) (-Math.PI * 0.5D + (i - 0.5D) * step);
            addDivider(consumer, matrix, centerX, centerY, angle, INNER_RADIUS, OUTER_RADIUS + RING_WIDTH);
        }
        graphics.flush();
    }

    private void drawInnerDisc(GuiGraphics graphics, int centerX, int centerY) {
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        VertexConsumer consumer = graphics.bufferSource().getBuffer(RenderType.gui());
        Matrix4f matrix = graphics.pose().last().pose();
        addCircle(consumer, matrix, centerX, centerY, INNER_RADIUS, 0.03F, 0.02F, 0.01F, 0.86F);
        graphics.flush();
    }

    private void drawIconsAndLabels(GuiGraphics graphics, Font font, int centerX, int centerY,
            float step, WheelAction[] actions) {
        for (int i = 0; i < actions.length; i++) {
            WheelAction action = actions[i];
            double angle = -Math.PI * 0.5D + step * i;
            int iconX = (int) Math.round(centerX + Math.cos(angle) * ICON_RADIUS) - 8;
            int iconY = (int) Math.round(centerY + Math.sin(angle) * ICON_RADIUS) - 8;
            boolean selected = i == selection;
            boolean disabled = action.isCoolingDown() || action.isLocked();

            if (disabled) {
                graphics.setColor(0.45F, 0.45F, 0.45F, 1.0F);
            }
            net.minecraft.world.item.ItemStack iconStack = action.isLocked()
                    ? new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.BARRIER)
                    : new ItemStack(action.icon());
            graphics.renderItem(iconStack, iconX, iconY);
            graphics.setColor(1.0F, 1.0F, 1.0F, 1.0F);

            int labelX = (int) Math.round(centerX + Math.cos(angle) * LABEL_RADIUS);
            int labelY = (int) Math.round(centerY + Math.sin(angle) * LABEL_RADIUS);
            int labelWidth = Math.round(font.width(action.label()) * 0.75F);
            graphics.fill(labelX - labelWidth / 2 - 3, labelY - 6, labelX + labelWidth / 2 + 3,
                    labelY + 6, 0x88000000);
            int color = disabled ? 0xFFAAAAAA : labelColor(action.color(), selected);
            drawScaledCentered(graphics, font, action.label(), labelX, labelY - 4, 0.75F, color);

            if (action.isCoolingDown() && SummonConfig.SHOW_RECALL_COOLDOWN.get()) {
                int seconds = (SummonClientState.recallReadyTicks() + 19) / 20;
                Component cooldown = Component.literal(seconds + "s");
                drawScaledCentered(graphics, font, cooldown, iconX + 8, iconY + 18, 0.75F, 0xFFCCCCCC);
            }
        }
    }

    private void drawDescription(GuiGraphics graphics, Font font, WheelAction action) {
        Component description = action.description();
        int width = font.width(description);
        int centerX = graphics.guiWidth() / 2;
        int top = 18;
        graphics.fill(centerX - width / 2 - 4, top - 2, centerX + width / 2 + 4, top + 12, 0x99000000);
        graphics.drawCenteredString(font, description, centerX, top + 1, 0xFFFFFFFF);
    }

    private void drawScaledCentered(GuiGraphics graphics, Font font, Component text, int x, int y,
            float scale, int color) {
        graphics.pose().pushPose();
        graphics.pose().translate(x, y, 0.0F);
        graphics.pose().scale(scale, scale, 1.0F);
        graphics.drawCenteredString(font, text, 0, 0, color);
        graphics.pose().popPose();
    }

    private void addTriangle(VertexConsumer consumer, Matrix4f matrix, int centerX, int centerY,
            float start, float end, float radius, float red, float green, float blue, float alpha) {
        consumer.addVertex(matrix, centerX, centerY, 0.0F).setColor(red, green, blue, alpha);
        consumer.addVertex(matrix,
                centerX + (float) Math.cos(start) * radius,
                centerY + (float) Math.sin(start) * radius,
                0.0F).setColor(red, green, blue, alpha);
        consumer.addVertex(matrix,
                centerX + (float) Math.cos(end) * radius,
                centerY + (float) Math.sin(end) * radius,
                0.0F).setColor(red, green, blue, alpha);
        consumer.addVertex(matrix, centerX, centerY, 0.0F).setColor(red, green, blue, alpha);
    }

    private void addBand(VertexConsumer consumer, Matrix4f matrix, int centerX, int centerY,
            float start, float end, float inner, float outer,
            float red, float green, float blue, float alpha) {
        consumer.addVertex(matrix,
                centerX + (float) Math.cos(start) * inner,
                centerY + (float) Math.sin(start) * inner,
                0.0F).setColor(red, green, blue, alpha);
        consumer.addVertex(matrix,
                centerX + (float) Math.cos(start) * outer,
                centerY + (float) Math.sin(start) * outer,
                0.0F).setColor(red, green, blue, alpha);
        consumer.addVertex(matrix,
                centerX + (float) Math.cos(end) * outer,
                centerY + (float) Math.sin(end) * outer,
                0.0F).setColor(red, green, blue, alpha);
        consumer.addVertex(matrix,
                centerX + (float) Math.cos(end) * inner,
                centerY + (float) Math.sin(end) * inner,
                0.0F).setColor(red, green, blue, alpha);
    }

    private void addDivider(VertexConsumer consumer, Matrix4f matrix, int centerX, int centerY,
            float angle, float inner, float outer) {
        float half = 1.0F;
        float cos = (float) Math.cos(angle);
        float sin = (float) Math.sin(angle);
        float nx = -sin * half;
        float ny = cos * half;
        consumer.addVertex(matrix, centerX + cos * inner + nx, centerY + sin * inner + ny, 0.0F)
                .setColor(1.0F, 1.0F, 1.0F, 0.35F);
        consumer.addVertex(matrix, centerX + cos * outer + nx, centerY + sin * outer + ny, 0.0F)
                .setColor(1.0F, 1.0F, 1.0F, 0.35F);
        consumer.addVertex(matrix, centerX + cos * outer - nx, centerY + sin * outer - ny, 0.0F)
                .setColor(1.0F, 1.0F, 1.0F, 0.35F);
        consumer.addVertex(matrix, centerX + cos * inner - nx, centerY + sin * inner - ny, 0.0F)
                .setColor(1.0F, 1.0F, 1.0F, 0.35F);
    }

    private void addCircle(VertexConsumer consumer, Matrix4f matrix, int centerX, int centerY,
            float radius, float red, float green, float blue, float alpha) {
        int segments = 40;
        for (int i = 0; i < segments; i++) {
            float start = (float) (TWO_PI * i / segments);
            float end = (float) (TWO_PI * (i + 1) / segments);
            addTriangle(consumer, matrix, centerX, centerY, start, end, radius, red, green, blue, alpha);
        }
    }

    /** Keeps the order colour on the label and makes the selected one clearly brighter. */
    private static int labelColor(int color, boolean selected) {
        float amount = selected ? 0.45F : 0.2F;
        int red = (color >> 16) & 0xFF;
        int green = (color >> 8) & 0xFF;
        int blue = color & 0xFF;
        red = Math.round(red + (255 - red) * amount);
        green = Math.round(green + (255 - green) * amount);
        blue = Math.round(blue + (255 - blue) * amount);
        return 0xFF000000 | (red << 16) | (green << 8) | blue;
    }

    private static float red(int color) {
        return ((color >> 16) & 0xFF) / 255.0F;
    }

    private static float green(int color) {
        return ((color >> 8) & 0xFF) / 255.0F;
    }

    private static float blue(int color) {
        return (color & 0xFF) / 255.0F;
    }

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(SighmonkSummons.MOD_ID, path);
    }
}
