package dev.sighmonk.summons;

import io.redspace.ironsspellbooks.capabilities.magic.SummonManager;
import io.redspace.ironsspellbooks.entity.mobs.IMagicSummon;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.OwnableEntity;
import org.jetbrains.annotations.Nullable;

public final class SummonGoals {
    public static boolean isSummon(Entity entity) {
        return entity instanceof IMagicSummon;
    }

    public static boolean isControllable(Mob mob) {
        return isSummon(mob);
    }

    public static @Nullable LivingEntity owner(Mob mob) {
        if (mob.level().isClientSide) {
            return null;
        }
        if (SummonManager.getOwner(mob) instanceof LivingEntity living) {
            return living;
        }
        if (mob instanceof OwnableEntity ownable && ownable.getOwner() instanceof LivingEntity living) {
            return living;
        }
        return null;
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
    }

    private SummonGoals() {
    }
}

