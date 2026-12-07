package dev.sighmonk.summons;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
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
                SummonOrderService.activeOrder(player),
                summons.size(),
                SummonSmartMode.isActive(player),
                SummonUnlocks.stored(player),
                SummonUnlocks.lockedFor(player),
                ControlItemCheck.canControl(player),
                ownedMobIds(player, summons));
    }

    /**
     * Sound muting also covers sitting pets, horses and owned mobs outside the order
     * allowlist, so the id set is wider than the roster.
     */
    private static List<UUID> ownedMobIds(ServerPlayer player, List<Mob> summons) {
        Set<UUID> ids = new LinkedHashSet<>();
        for (Mob mob : summons) {
            ids.add(mob.getUUID());
        }
        double radius = SummonConfig.PET_SCAN_RADIUS.get();
        for (Mob mob : player.serverLevel().getEntitiesOfClass(Mob.class,
                player.getBoundingBox().inflate(radius),
                mob -> SummonSources.ownerOf(mob) == player)) {
            ids.add(mob.getUUID());
        }
        return List.copyOf(ids);
    }

    private SummonStateService() {
    }
}
