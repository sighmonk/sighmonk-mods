package dev.sighmonk.summons;

import java.util.EnumSet;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.Goal;
import org.jetbrains.annotations.Nullable;

public final class SummonGuardTargetGoal extends Goal {
    private final Mob mob;
    private @Nullable LivingEntity target;

    public SummonGuardTargetGoal(Mob mob) {
        this.mob = mob;
        setFlags(EnumSet.of(Flag.TARGET));
    }

    @Override
    public boolean canUse() {
        if (SummonOrderData.read(mob).order() != SummonOrder.GUARD) {
            return false;
        }
        LivingEntity owner = SummonGoals.owner(mob);
        if (owner == null) {
            return false;
        }
        LivingEntity current = mob.getTarget();
        if (current != null && current.isAlive() && !SummonAllies.isAlly(current, owner)) {
            return false;
        }
        double engage = SummonConfig.GUARD_ENGAGE_RADIUS.get();
        target = SummonOrderService.nearestThreat(mob, owner, owner, engage);
        return target != null && target != current;
    }

    @Override
    public void start() {
        if (target != null) {
            mob.setTarget(target);
        }
    }
}
