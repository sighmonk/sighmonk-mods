package dev.sighmonk.summons;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Mob;

/**
 * Marks a player as managing modes per summon. Enabling it restores the modes saved from the
 * roster; a global order from the wheel or /summons turns it off again.
 */
public final class SummonSmartMode {
    public static final String ORDER_ID = "smart";
    private static final String KEY = "sighmonk_summons_smart";

    public static boolean isEnabled() {
        return SummonConfig.SMART_MODE_ENABLED.get();
    }

    public static boolean isActive(ServerPlayer player) {
        return isEnabled() && player.getPersistentData().getBoolean(KEY);
    }

    public static void setActive(ServerPlayer player, boolean active) {
        if (active && !isEnabled()) {
            return;
        }
        player.getPersistentData().putBoolean(KEY, active);
        SummonOrderService.invalidate(player);
        if (!active) {
            return;
        }
        for (Mob mob : SummonOrderService.rosterSummons(player)) {
            SummonRosterMemory.restore(mob);
        }
        SummonRosterService.send(player);
        SummonStateService.send(player);
    }

    private SummonSmartMode() {
    }
}
