package dev.sighmonk.summons;

import net.minecraft.server.level.ServerPlayer;

/**
 * Marks a player as managing modes per summon. The roster writes each summon's mode directly, so
 * smart mode never rewrites them; a global order from the wheel or /summons turns it off again.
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
    }

    private SummonSmartMode() {
    }
}
