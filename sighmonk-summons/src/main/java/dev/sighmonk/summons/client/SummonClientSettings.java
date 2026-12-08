package dev.sighmonk.summons.client;

import dev.sighmonk.summons.SummonSettings;
import dev.sighmonk.summons.SummonSettingsPayload;
import dev.sighmonk.summons.SummonSettingsRequestPayload;
import dev.sighmonk.summons.SummonSettingsUpdatePayload;
import net.minecraft.client.Minecraft;

public final class SummonClientSettings {
    public static void request() {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player != null && minecraft.player.connection != null) {
            minecraft.player.connection.send(new SummonSettingsRequestPayload());
        }
    }

    public static void update(SummonSettings settings) {
        SummonClientState.setSettings(settings);
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player != null && minecraft.player.connection != null) {
            minecraft.player.connection.send(new SummonSettingsUpdatePayload(settings));
        }
    }

    public static void handle(SummonSettingsPayload payload) {
        SummonClientState.setSettings(payload.settings());
        if (Minecraft.getInstance().screen instanceof SummonSettingsScreen screen) {
            screen.applySettings(payload.settings());
        }
    }

    private SummonClientSettings() {
    }
}
