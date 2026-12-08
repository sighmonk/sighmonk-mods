package dev.sighmonk.summons;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.network.PacketDistributor;

public final class SummonSettingsService {
    public static void send(ServerPlayer player) {
        if (player.connection == null) {
            return;
        }
        PacketDistributor.sendToPlayer(player, new SummonSettingsPayload(SummonPlayerSettings.read(player)));
    }

    public static void apply(ServerPlayer player, SummonSettings settings) {
        SummonPlayerSettings.write(player, settings);
        SummonOrderService.invalidate(player);
        for (Mob mob : SummonOrderService.ownedSummons(player)) {
            enforceTarget(mob, settings);
            SummonGlowService.refresh(mob);
        }
        SummonRosterService.send(player);
        SummonStateService.send(player);
        if (player.connection != null) {
            PacketDistributor.sendToPlayer(player, new SummonSettingsPayload(settings));
        }
    }

    private static void enforceTarget(Mob mob, SummonSettings settings) {
        LivingEntity target = mob.getTarget();
        if (target == null) {
            return;
        }
        if (target instanceof Player && !settings.pvp()) {
            mob.setTarget(null);
        } else if (target instanceof Mob && !(target instanceof Enemy)
                && !settings.attackPassiveMobs()) {
            mob.setTarget(null);
        }
    }

    private SummonSettingsService() {
    }
}
