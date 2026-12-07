package dev.sighmonk.summons.client;

import dev.sighmonk.summons.SummonClientConfig;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Checkbox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.common.ModConfigSpec;

/** Client-side volume and sound-group settings for the local player's summons. */
public final class SummonSettingsScreen extends Screen {
    private static final int SLIDER_WIDTH = 220;
    private static final int CHECKBOX_GAP = 22;

    private final Screen parent;
    private VolumeSlider slider;

    public SummonSettingsScreen(Screen parent) {
        super(Component.translatable("screen.sighmonk_summons.settings.title"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        int left = width / 2 - SLIDER_WIDTH / 2;
        slider = addRenderableWidget(new VolumeSlider(left, height / 2 - 58, SLIDER_WIDTH, 20,
                SummonClientConfig.SUMMON_VOLUME.get()));

        int y = height / 2 - 28;
        addCheckbox(left, y, "screen.sighmonk_summons.settings.idle", SummonClientConfig.VOLUME_IDLE);
        y += CHECKBOX_GAP;
        addCheckbox(left, y, "screen.sighmonk_summons.settings.steps", SummonClientConfig.VOLUME_STEPS);
        y += CHECKBOX_GAP;
        addCheckbox(left, y, "screen.sighmonk_summons.settings.attack", SummonClientConfig.VOLUME_ATTACK);
        y += CHECKBOX_GAP;
        addCheckbox(left, y, "screen.sighmonk_summons.settings.hurt", SummonClientConfig.VOLUME_HURT);
        y += CHECKBOX_GAP;
        addCheckbox(left, y, "screen.sighmonk_summons.settings.other", SummonClientConfig.VOLUME_OTHER);

        addRenderableWidget(Button.builder(CommonComponents.GUI_DONE, button -> onClose())
                .bounds(width / 2 - 50, height - 32, 100, 20)
                .build());
    }

    private void addCheckbox(int x, int y, String key, ModConfigSpec.BooleanValue value) {
        Checkbox checkbox = Checkbox.builder(Component.translatable(key), font)
                .pos(x, y)
                .maxWidth(SLIDER_WIDTH)
                .selected(value.get())
                .onValueChange((box, selected) -> {
                    value.set(selected);
                    SummonClientConfig.SPEC.save();
                })
                .build();
        addRenderableWidget(checkbox);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        graphics.drawCenteredString(font, title, width / 2, 20, 0xFFFFFF);
        graphics.drawCenteredString(font,
                Component.translatable("screen.sighmonk_summons.settings.hint"),
                width / 2, 36, 0xAAAAAA);
    }

    @Override
    public void removed() {
        if (slider != null) {
            SummonClientConfig.SUMMON_VOLUME.set(slider.volume());
            SummonClientConfig.SPEC.save();
        }
    }

    @Override
    public void onClose() {
        minecraft.setScreen(parent);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    private static final class VolumeSlider extends AbstractSliderButton {
        private VolumeSlider(int x, int y, int width, int height, double value) {
            super(x, y, width, height, Component.empty(), value);
            updateMessage();
        }

        private double volume() {
            return value;
        }

        @Override
        protected void updateMessage() {
            setMessage(Component.translatable("screen.sighmonk_summons.settings.volume",
                    Math.round(value * 100.0D)));
        }

        @Override
        protected void applyValue() {
            SummonClientConfig.SUMMON_VOLUME.set(value);
        }
    }
}
