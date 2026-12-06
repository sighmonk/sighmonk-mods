package dev.sighmonk.summons;

import io.redspace.ironsspellbooks.capabilities.magic.SummonManager;
import io.redspace.ironsspellbooks.entity.mobs.IMagicSummon;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import org.jetbrains.annotations.Nullable;

public final class SummonGoals {
    public static boolean isSummon(Entity entity) {
        return entity instanceof IMagicSummon;
    }

    public static @Nullable LivingEntity owner(Mob mob) {
        if (mob.level().isClientSide) {
            return null;
        }
        return SummonManager.getOwner(mob) instanceof LivingEntity living ? living : null;
    }

    public static void ensure(Mob mob) {
        if (!isSummon(mob)) {
            return;
        }
        boolean installed = mob.goalSelector.getAvailableGoals().stream()
                .anyMatch(wrapped -> wrapped.getGoal() instanceof SummonOrderGoal);
        if (!installed) {
            mob.goalSelector.addGoal(0, new SummonOrderGoal(mob));
            mob.targetSelector.addGoal(0, new SummonAttackTargetGoal(mob));
        }
    }

    public static void abandonAttack(Mob mob, SummonOrderData data) {
        data.restorePrevious().write(mob);
        mob.setTarget(null);
    }

    private SummonGoals() {
    }
}
