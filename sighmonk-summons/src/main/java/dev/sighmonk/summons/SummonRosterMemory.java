package dev.sighmonk.summons;

import net.minecraft.world.entity.Mob;
import org.jetbrains.annotations.Nullable;

/**
 * Remembers the mode a player picked in the roster so smart mode can restore it after a global
 * order from the wheel or a command.
 */
public final class SummonRosterMemory {
    private static final String KEY = "sighmonk_roster_mode";

    public static void remember(Mob mob, SummonOrder order) {
        mob.getPersistentData().putString(KEY, order.id());
    }

    public static @Nullable SummonOrder recall(Mob mob) {
        String id = mob.getPersistentData().getString(KEY);
        return id.isEmpty() ? null : SummonOrder.byId(id).orElse(null);
    }

    /** Applies the remembered mode; returns true when it changed the order. */
    public static boolean restore(Mob mob) {
        SummonOrder order = recall(mob);
        if (order == null || SummonOrderData.read(mob).order() == order) {
            return false;
        }
        SummonOrderData.forOrder(order, mob).write(mob);
        SummonGoals.ensure(mob);
        SummonGlowService.refresh(mob);
        mob.setTarget(null);
        return true;
    }

    private SummonRosterMemory() {
    }
}
