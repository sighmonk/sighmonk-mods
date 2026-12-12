package dev.sighmonk.bosses.end.phases;

import java.util.EnumSet;
import net.minecraft.world.entity.ai.goal.Goal;

/**
 * Claims the move and look flags so Fiw Bosses' own movement controller stays out of the way; the
 * {@link DragonEncounter} drives the body. Without it the hover controller would fight every dive.
 */
final class DragonHoldGoal extends Goal {
    DragonHoldGoal() {
        setFlags(EnumSet.of(Goal.Flag.MOVE, Goal.Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        return true;
    }

    @Override
    public boolean canContinueToUse() {
        return true;
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public boolean isInterruptable() {
        return false;
    }

    @Override
    public void tick() {
        // Movement and attacks are executed by the encounter.
    }
}
