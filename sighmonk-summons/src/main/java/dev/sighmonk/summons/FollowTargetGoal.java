package dev.sighmonk.summons;

import java.util.EnumSet;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.Goal;
import org.jetbrains.annotations.Nullable;

/**
 * In the follow order, points the summon at whatever the owner last attacked. The memory
 * entry expires after {@code follow_focus_timeout_seconds}, so the summon returns to plain
 * follow without extra state.
 */
public final class FollowTargetGoal extends Goal {
    private final Mob mob;
    private @Nullable LivingEntity owner;
    private @Nullable LivingEntity focus;

    public FollowTargetGoal(Mob mob) {
        this.mob = mob;
        setFlags(EnumSet.of(Flag.TARGET));
    }

    @Override
    public boolean canUse() {
        if (SummonOrderData.read(mob).order() != SummonOrder.FOLLOW || SummonSources.isSitting(mob)) {
            return false;
        }
        owner = SummonGoals.owner(mob);
        if (owner == null) {
            return false;
        }
        focus = focusFor(mob, owner);
        return focus != null && focus != mob.getTarget();
    }

    @Override
    public boolean canContinueToUse() {
        return focus != null && owner != null
                && SummonOrderData.read(mob).order() == SummonOrder.FOLLOW
                && !SummonSources.isSitting(mob)
                && focus == focusFor(mob, owner);
    }

    @Override
    public void start() {
        if (focus != null) {
            mob.setTarget(focus);
        }
    }

    @Override
    public void tick() {
        if (focus != null && mob.getTarget() != focus) {
            mob.setTarget(focus);
        }
    }

    @Override
    public void stop() {
        if (mob.getTarget() == focus) {
            mob.setTarget(null);
        }
        focus = null;
        owner = null;
    }

    /** The owner's recent target if it is still a valid focus for this summon. */
    public static @Nullable LivingEntity focusFor(Mob mob, LivingEntity owner) {
        if (!SummonConfig.FOLLOW_FOCUS_ENABLED.get()) {
            return null;
        }
        int timeout = SummonConfig.FOLLOW_FOCUS_TIMEOUT_SECONDS.get() * 20;
        LivingEntity recent = SummonThreatMemory.recentAttack(owner, timeout);
        if (recent == null || recent == mob || !recent.isAlive()) {
            return null;
        }
        if (SummonAllies.isAlly(recent, owner) || SummonAllies.isExcluded(recent)) {
            return null;
        }
        if (recent instanceof net.minecraft.world.entity.player.Player
                && !SummonPlayerSettings.pvp(owner)) {
            return null;
        }
        double radius = SummonConfig.FOLLOW_FOCUS_RADIUS.get();
        return recent.distanceToSqr(owner) <= radius * radius ? recent : null;
    }
}
