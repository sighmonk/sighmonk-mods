package dev.sighmonk.summons;

import java.util.List;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Mob;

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
        if (active) {
            SummonAutoRoles.applyAll(player);
            applyAll(player);
        }
    }

    public static void applyAll(ServerPlayer player) {
        List<Mob> summons = SummonOrderService.ownedSummons(player);
        if (summons.isEmpty()) {
            return;
        }
        SummonOrderService.apply(summons, SummonSmartMode::roleOrder);
    }

    public static void applyRole(ServerPlayer player, Mob mob) {
        SummonOrderData data = roleOrder(mob);
        data.write(mob);
        SummonGoals.ensure(mob);
        SummonGlowService.refresh(mob);
        mob.setTarget(null);
    }

    public static SummonOrderData roleOrder(Mob mob) {
        SummonOrderData data = SummonOrderData.read(mob);
        SummonOrder order = data.role() == SummonRole.ATTACK ? SummonOrder.AGGRESSIVE : SummonOrder.GUARD;
        double radius = order == SummonOrder.GUARD ? SummonConfig.GUARD_RADIUS.get() : 0.0D;
        return SummonOrderData.order(order, null, radius).withRole(data.role());
    }

    private SummonSmartMode() {
    }
}
