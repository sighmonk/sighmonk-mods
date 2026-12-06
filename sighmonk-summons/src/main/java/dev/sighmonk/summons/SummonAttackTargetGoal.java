package dev.sighmonk.summons;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.target.TargetGoal;
import org.jetbrains.annotations.Nullable;

public final class SummonAttackTargetGoal extends TargetGoal {
    private final Mob summon;
    private @Nullable LivingEntity desired;

    public SummonAttackTargetGoal(Mob summon) {
        super(summon, false, false);
        this.summon = summon;
    }

    @Override
    public boolean canUse() {
        SummonOrderData data = SummonOrderData.read(summon);
        if (data.order() != SummonOrder.ATTACK || data.target() == null) {
            return false;
        }
        desired = SummonOrderService.resolveTarget(summon, data.target());
        if (desired == null) {
            SummonGoals.abandonAttack(summon, data);
            return false;
        }
        return summon.getTarget() != desired;
    }

    @Override
    public void start() {
        if (desired != null) {
            summon.setTarget(desired);
        }
    }

    @Override
    public boolean canContinueToUse() {
        return false;
    }
}
