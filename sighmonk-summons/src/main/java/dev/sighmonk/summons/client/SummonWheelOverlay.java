package dev.sighmonk.summons.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.sighmonk.summons.SighmonkSummons;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.LayeredDraw;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec2;
import org.joml.Matrix4f;

public final class SummonWheelOverlay implements LayeredDraw.Layer {
    public static final SummonWheelOverlay INSTANCE = new SummonWheelOverlay();

    private static final String[] LABEL_KEYS = {
            "screen.sighmonk_summons.follow",
            "screen.sighmonk_summons.stay",
            "screen.sighmonk_summons.guard",
            "screen.sighmonk_summons.passive",
            "screen.sighmonk_summons.attack",
            "screen.sighmonk_summons.goto",
            "screen.sighmonk_summons.recall"
    };
    private static final String[] COMMANDS = {
            "summons follow",
            "summons stay",
            "summons guard",
            "summons passive",
            "summons attack",
            "summons goto",
            "summons recall"
    };
    private static final float INNER_RADIUS = 28.0F;
    private static final float LABEL_RADIUS = 64.0F;
    private static final float OUTER_RADIUS = 92.0F;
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
        active = true;
        minecraft.mouseHandler.releaseMouse();
    }

    private void close(Minecraft minecraft, boolean execute) {
        if (!active) {
            return;
        }
        active = false;
        if (execute && minecraft.player != null && minecraft.player.connection != null) {
            minecraft.player.connection.sendCommand(COMMANDS[selection]);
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

        double step = TWO_PI / LABEL_KEYS.length;
        double normalized = (Math.atan2(dy, dx) + Math.PI * 0.5D) % TWO_PI;
        if (normalized < 0.0D) {
            normalized += TWO_PI;
        }
        int index = (int) Math.floor(((normalized + step * 0.5D) % TWO_PI) / step);
        index = Mth.clamp(index, 0, LABEL_KEYS.length - 1);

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
        float step = (float) (TWO_PI / LABEL_KEYS.length);
        Font font = minecraft.font;

        drawSectors(graphics, centerX, centerY, step);
        drawCenter(graphics, centerX, centerY);

        for (int i = 0; i < LABEL_KEYS.length; i++) {
            double angle = -Math.PI * 0.5D + step * i;
            int x = (int) Math.round(centerX + Math.cos(angle) * LABEL_RADIUS);
            int y = (int) Math.round(centerY + Math.sin(angle) * LABEL_RADIUS);
            Component label = Component.translatable(LABEL_KEYS[i]);
            int width = font.width(label);
            boolean selected = i == selection;
            graphics.fill(x - width / 2 - 3, y - 7, x + width / 2 + 3, y + 7,
                    selected ? 0xAA5B4A22 : 0x77000000);
            graphics.drawCenteredString(font, label, x, y - 4, selected ? 0xFFFFE08A : 0xFFDDDDDD);
        }

        Component selectedLabel = Component.translatable(LABEL_KEYS[selection]);
        graphics.drawCenteredString(font, selectedLabel, centerX, centerY - 10, 0xFFFFE08A);
        graphics.drawCenteredString(font, Component.translatable("screen.sighmonk_summons.release"),
                centerX, centerY + 2, 0xFFBBBBBB);
        graphics.drawCenteredString(font, Component.translatable("screen.sighmonk_summons.choose"),
                centerX, centerY + 13, 0xFF888888);
    }

    private void drawSectors(GuiGraphics graphics, int centerX, int centerY, float step) {
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        VertexConsumer consumer = graphics.bufferSource().getBuffer(RenderType.gui());
        Matrix4f matrix = graphics.pose().last().pose();
        for (int i = 0; i < LABEL_KEYS.length; i++) {
            float start = (float) (-Math.PI * 0.5D + (i - 0.5D) * step);
            float end = start + step;
            if (i == selection) {
                addTriangle(consumer, matrix, centerX, centerY, start, end, OUTER_RADIUS,
                        0.80F, 0.70F, 0.35F, 0.78F);
            } else {
                addTriangle(consumer, matrix, centerX, centerY, start, end, OUTER_RADIUS,
                        0.03F, 0.02F, 0.01F, 0.62F);
            }
        }
        graphics.flush();
    }

    private void drawCenter(GuiGraphics graphics, int centerX, int centerY) {
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        VertexConsumer consumer = graphics.bufferSource().getBuffer(RenderType.gui());
        Matrix4f matrix = graphics.pose().last().pose();
        addCircle(consumer, matrix, centerX, centerY, INNER_RADIUS, 0.03F, 0.02F, 0.01F, 0.88F);
        graphics.flush();
    }

    private void addTriangle(VertexConsumer consumer, Matrix4f matrix, int centerX, int centerY,
            float start, float end, float radius, float red, float green, float blue, float alpha) {
        consumer.addVertex(matrix, centerX, centerY, 0.0F).setColor(red, green, blue, alpha);
        consumer.addVertex(matrix,
                centerX + (float) Math.cos(start) * radius,
                centerY + (float) Math.sin(start) * radius, 0.0F).setColor(red, green, blue, alpha);
        consumer.addVertex(matrix,
                centerX + (float) Math.cos(end) * radius,
                centerY + (float) Math.sin(end) * radius, 0.0F).setColor(red, green, blue, alpha);
        consumer.addVertex(matrix, centerX, centerY, 0.0F).setColor(red, green, blue, alpha);
    }

    private void addCircle(VertexConsumer consumer, Matrix4f matrix, int centerX, int centerY,
            float radius, float red, float green, float blue, float alpha) {
        int segments = 32;
        for (int i = 0; i < segments; i++) {
            float start = (float) (TWO_PI * i / segments);
            float end = (float) (TWO_PI * (i + 1) / segments);
            addTriangle(consumer, matrix, centerX, centerY, start, end, radius, red, green, blue, alpha);
        }
    }

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(SighmonkSummons.MOD_ID, path);
    }
}
