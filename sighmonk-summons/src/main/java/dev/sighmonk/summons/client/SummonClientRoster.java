package dev.sighmonk.summons.client;

import dev.sighmonk.summons.SummonDetailPayload;
import dev.sighmonk.summons.SummonRosterPayload;
import dev.sighmonk.summons.SummonRosterRequestPayload;
import net.minecraft.client.Minecraft;

public final class SummonClientRoster {
    public static void open() {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null || minecraft.player.connection == null || minecraft.screen != null) {
            return;
        }
        if (!SummonClientState.hasControlItem()) {
            minecraft.player.displayClientMessage(
                    net.minecraft.network.chat.Component.translatable(
                            "message.sighmonk_summons.bracelet_required"), true);
            return;
        }
        requested = true;
        minecraft.player.connection.send(new SummonRosterRequestPayload());
        minecraft.setScreen(new SummonRosterScreen());
    }

    public static void handle(SummonRosterPayload payload) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.screen instanceof SummonRosterScreen screen) {
            screen.setEntries(payload.entries(), payload.activeSummons(), payload.maxSummons());
        } else if (requested) {
            minecraft.setScreen(new SummonRosterScreen(payload.entries(), payload.activeSummons(),
                    payload.maxSummons()));
        }
        requested = false;
    }

    public static void handleDetail(SummonDetailPayload payload) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.screen instanceof SummonRosterScreen screen) {
            screen.setDetail(payload);
        }
    }

    private static boolean requested;

    private SummonClientRoster() {
    }
}
