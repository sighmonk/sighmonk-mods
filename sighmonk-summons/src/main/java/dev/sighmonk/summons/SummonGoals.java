package dev.sighmonk.summons;

import io.redspace.ironsspellbooks.entity.mobs.IMagicSummon;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import org.jetbrains.annotations.Nullable;

public final class SummonGoals {
    public static boolean isSummon(Entity entity) {
        return entity instanceof IMagicSummon;
    }

    public static boolean isControllable(Mob mob) {
        return SummonSources.isControllable(mob);
    }

    public static @Nullable LivingEntity owner(Mob mob) {
        return SummonSources.ownerOf(mob);
    }

    public static void ensure(Mob mob) {
        if (!isControllable(mob)) {
            return;
        }
        boolean installed = mob.goalSelector.getAvailableGoals().stream()
                .anyMatch(wrapped -> wrapped.getGoal() instanceof SummonOrderGoal);
        if (!installed) {
            mob.goalSelector.addGoal(0, new SummonOrderGoal(mob));
            mob.targetSelector.addGoal(0, new SummonAggressiveTargetGoal(mob));
            mob.targetSelector.addGoal(1, new SummonGuardTargetGoal(mob));
        }
        boolean followInstalled = mob.targetSelector.getAvailableGoals().stream()
                .anyMatch(wrapped -> wrapped.getGoal() instanceof FollowTargetGoal);
        if (!followInstalled) {
            mob.targetSelector.addGoal(2, new FollowTargetGoal(mob));
        }
    }

    private SummonGoals() {
    }
}

