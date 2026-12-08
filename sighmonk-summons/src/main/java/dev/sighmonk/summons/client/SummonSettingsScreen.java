package dev.sighmonk.summons.client;

import dev.sighmonk.summons.SummonSettings;
import java.util.function.Consumer;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Checkbox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;

/** Per-player summon options, opened from the roster screen. */
public final class SummonSettingsScreen extends Screen {
    private static final int WIDTH = 220;
    private static final int CHECKBOX_GAP = 22;

    private final Screen parent;
    private SummonSettings settings;
    private boolean requested;

    public SummonSettingsScreen(Screen parent) {
        super(Component.translatable("screen.sighmonk_summons.settings.title"));
        this.parent = parent;
        this.settings = SummonClientState.settings();
    }

    @Override
    protected void init() {
        if (!requested) {
            requested = true;
            SummonClientSettings.request();
        }
        settings = SummonClientState.settings();

        int left = width / 2 - WIDTH / 2;
        int top = height / 2 - 74;
        addRenderableWidget(Button.builder(
                        Component.translatable("screen.sighmonk_summons.settings.sound"),
                        button -> minecraft.setScreen(new SummonSoundScreen(this)))
                .bounds(left, top, WIDTH, 20)
                .build());

        int y = top + 28;
        addCheckbox(left, y, "screen.sighmonk_summons.settings.glow_mobs",
                settings.glowMobs(), value -> settings = settings.withGlowMobs(value));
        y += CHECKBOX_GAP;
        addCheckbox(left, y, "screen.sighmonk_summons.settings.glow_pets",
                settings.glowPets(), value -> settings = settings.withGlowPets(value));
        y += CHECKBOX_GAP;
        addCheckbox(left, y, "screen.sighmonk_summons.settings.include_pets",
                settings.includePetsInRoster(),
                value -> settings = settings.withIncludePetsInRoster(value));
        y += CHECKBOX_GAP;
        addCheckbox(left, y, "screen.sighmonk_summons.settings.friendly_fire",
                settings.friendlyFire(), value -> settings = settings.withFriendlyFire(value));
        y += CHECKBOX_GAP;
        addCheckbox(left, y, "screen.sighmonk_summons.settings.attack_passive",
                settings.attackPassiveMobs(),
                value -> settings = settings.withAttackPassiveMobs(value));
        y += CHECKBOX_GAP;
        addCheckbox(left, y, "screen.sighmonk_summons.settings.pvp",
                settings.pvp(), value -> settings = settings.withPvp(value));

        addRenderableWidget(Button.builder(CommonComponents.GUI_DONE, button -> onClose())
                .bounds(width / 2 - 50, height - 32, 100, 20)
                .build());
    }

    private void addCheckbox(int x, int y, String key, boolean selected, Consumer<Boolean> setter) {
        Checkbox checkbox = Checkbox.builder(Component.translatable(key), font)
                .pos(x, y)
                .maxWidth(WIDTH)
                .selected(selected)
                .onValueChange((box, value) -> {
                    setter.accept(value);
                    SummonClientSettings.update(settings);
                })
                .build();
        addRenderableWidget(checkbox);
    }

    /** Refreshes the checkboxes after the server sends the stored values. */
    public void applySettings(SummonSettings value) {
        this.settings = value;
        if (minecraft != null) {
            rebuildWidgets();
        }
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
    public void onClose() {
        minecraft.setScreen(parent);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
