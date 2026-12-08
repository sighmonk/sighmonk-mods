package dev.sighmonk.summons;

import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;

@EventBusSubscriber(modid = SighmonkSummons.MOD_ID)
public final class SummonPlayerEvents {
    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            SummonStateService.send(player);
            SummonSettingsService.send(player);
        }
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            SummonOrderService.invalidate(player);
            SummonThreatMemory.clear(player.getUUID());
        }
    }

    @SubscribeEvent
    public static void onRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            SummonOrderService.invalidate(player);
            SummonThreatMemory.clear(player.getUUID());
            SummonStateService.send(player);
            SummonSettingsService.send(player);
        }
    }

    @SubscribeEvent
    public static void onChangedDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            SummonOrderService.invalidate(player);
            SummonThreatMemory.clear(player.getUUID());
            SummonStateService.send(player);
            SummonSettingsService.send(player);
        }
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        SummonThreatMemory.clearAll();
    }

    private SummonPlayerEvents() {
    }
}
