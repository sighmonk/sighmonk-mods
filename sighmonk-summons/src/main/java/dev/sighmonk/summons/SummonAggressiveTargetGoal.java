package dev.sighmonk.summons;

import java.util.EnumSet;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.Goal;
import org.jetbrains.annotations.Nullable;

/**
 * Keeps an aggressive summon on its own target. The goal runs for the whole aggressive order,
 * which both lets it rebalance targets every second and blocks the summon's own targeting goals
 * from re-locking a single enemy.
 */
public final class SummonAggressiveTargetGoal extends Goal {
    private static final int RETARGET_INTERVAL = 20;
    private final Mob mob;
    private int retargetIn;

    public SummonAggressiveTargetGoal(Mob mob) {
        this.mob = mob;
        setFlags(EnumSet.of(Flag.TARGET));
    }

    @Override
    public boolean canUse() {
        return SummonOrderData.read(mob).order() == SummonOrder.AGGRESSIVE
                && SummonGoals.owner(mob) != null
                && !SummonSources.isSitting(mob);
    }

    @Override
    public boolean canContinueToUse() {
        return canUse();
    }

    @Override
    public void start() {
        retargetIn = 0;
        LivingEntity owner = SummonGoals.owner(mob);
        if (owner == null) {
            return;
        }
        LivingEntity target = SummonOrderService.pickAggressiveTarget(mob, owner,
                SummonConfig.AGGRESSIVE_RADIUS.get());
        if (target != null) {
            mob.setTarget(target);
        }
    }

    @Override
    public void tick() {
        if (retargetIn-- > 0) {
            return;
        }
        retargetIn = RETARGET_INTERVAL;
        LivingEntity owner = SummonGoals.owner(mob);
        if (owner == null) {
            return;
        }
        double radius = SummonConfig.AGGRESSIVE_RADIUS.get();
        LivingEntity current = validTarget(owner);
        if (current == null) {
            LivingEntity target = SummonOrderService.pickAggressiveTarget(mob, owner, radius);
            if (target != null) {
                mob.setTarget(target);
            }
            return;
        }
        LivingEntity replacement = SummonOrderService.retargetAggressive(mob, owner, radius, current);
        if (replacement != null) {
            mob.setTarget(replacement);
        }
    }

    @Override
    public void stop() {
        if (SummonSources.isSitting(mob)) {
            mob.setTarget(null);
        }
    }

    private @Nullable LivingEntity validTarget(LivingEntity owner) {
        LivingEntity current = mob.getTarget();
        if (current == null || !current.isAlive() || SummonAllies.isAlly(current, owner)) {
            mob.setTarget(null);
            return null;
        }
        return current;
    }
}
