package dev.sighmonk.summons;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;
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
        target = SummonConfig.GUARD_ONLY_RETALIATE.get()
                ? retaliateTarget(owner, engage)
                : SummonOrderService.nearestThreat(mob, owner, owner, engage);
        return target != null && target != current;
    }

    private @Nullable LivingEntity retaliateTarget(LivingEntity owner, double engage) {
        int timeout = SummonConfig.GUARD_THREAT_MEMORY_SECONDS.get() * 20;
        List<LivingEntity> candidates = new ArrayList<>(3);
        addCandidate(candidates, SummonThreatMemory.recentAttacker(owner, timeout));
        addCandidate(candidates, SummonThreatMemory.recentAttacker(mob, timeout));
        addCandidate(candidates, SummonThreatMemory.recentAttack(owner, timeout));
        double radiusSqr = engage * engage;
        return candidates.stream()
                .filter(candidate -> SummonAllies.isValidTarget(candidate, mob, owner, radiusSqr))
                .min(Comparator.comparingDouble(candidate -> candidate.distanceToSqr(owner)))
                .orElse(null);
    }

    private static void addCandidate(List<LivingEntity> candidates, @Nullable LivingEntity candidate) {
        if (candidate != null && !candidates.contains(candidate)) {
            candidates.add(candidate);
        }
    }

    @Override
    public void start() {
        if (target != null) {
            mob.setTarget(target);
        }
    }
}
