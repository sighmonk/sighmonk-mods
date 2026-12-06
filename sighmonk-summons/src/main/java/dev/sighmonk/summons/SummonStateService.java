package dev.sighmonk.summons;

import java.util.List;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Mob;
import net.neoforged.neoforge.network.PacketDistributor;

public final class SummonStateService {
    public static void send(ServerPlayer player) {
        if (player.connection == null) {
            return;
        }
        PacketDistributor.sendToPlayer(player, build(player));
    }

    public static void sendAll(MinecraftServer server) {
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            send(player);
        }
    }

    public static SummonStatePayload build(ServerPlayer player) {
        List<Mob> summons = SummonOrderService.ownedSummons(player);
        return new SummonStatePayload(
                (int) Math.min(Integer.MAX_VALUE, SummonOrderService.recallReadyInTicks(player)),
                SummonOrderService.activeOrder(player),
                summons.size(),
                SummonSmartMode.isActive(player),
                SummonUnlocks.stored(player),
                SummonUnlocks.lockedFor(player),
                ControlItemCheck.canControl(player),
                summons.stream().map(Mob::getUUID).toList());
    }

    private SummonStateService() {
    }
}
