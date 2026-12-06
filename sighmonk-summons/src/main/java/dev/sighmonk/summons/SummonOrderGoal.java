package dev.sighmonk.summons;

import java.util.EnumSet;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.phys.Vec3;

public final class SummonOrderGoal extends Goal {
    private final Mob mob;
    private int recalc;

    public SummonOrderGoal(Mob mob) {
        this.mob = mob;
        setFlags(EnumSet.of(Flag.MOVE));
    }

    @Override
    public boolean canUse() {
        return shouldRun();
    }

    @Override
    public boolean canContinueToUse() {
        return shouldRun();
    }

    private boolean shouldRun() {
        SummonOrderData data = SummonOrderData.read(mob);
        return switch (data.order()) {
            case STAY -> stayActive(data);
            case GOTO -> gotoActive(data);
            case GUARD -> guardActive(data);
            case ATTACK -> {
                if (data.target() == null || SummonOrderService.resolveTarget(mob, data.target()) == null) {
                    SummonGoals.abandonAttack(mob, data);
                }
                yield false;
            }
            default -> false;
        };
    }

    private boolean stayActive(SummonOrderData data) {
        BlockPos anchor = anchor(data);
        double leash = SummonConfig.STAY_LEASH_RADIUS.get();
        LivingEntity target = mob.getTarget();
        if (target != null) {
            if (!target.isAlive() || target.distanceToSqr(Vec3.atCenterOf(anchor)) > leash * leash) {
                mob.setTarget(null);
            } else {
                return false;
            }
        }
        return true;
    }

    private boolean gotoActive(SummonOrderData data) {
        if (data.anchor() == null) {
            SummonOrderData.follow().write(mob);
            mob.setTarget(null);
            return false;
        }
        return true;
    }

    private boolean guardActive(SummonOrderData data) {
        LivingEntity owner = SummonGoals.owner(mob);
        if (owner == null) {
            return false;
        }
        double guardRadius = data.radius() > 0.0D ? data.radius() : SummonConfig.GUARD_RADIUS.get();
        double engage = SummonConfig.GUARD_ENGAGE_RADIUS.get();
        LivingEntity target = mob.getTarget();
        if (target != null) {
            if (!target.isAlive() || target.distanceToSqr(owner) > engage * engage) {
                mob.setTarget(null);
            } else if (mob.distanceToSqr(owner) <= (guardRadius + 4.0D) * (guardRadius + 4.0D)) {
                return false;
            } else {
                mob.setTarget(null);
            }
        }
        return true;
    }

    @Override
    public void start() {
        recalc = 0;
    }

    @Override
    public void stop() {
        mob.getNavigation().stop();
    }

    @Override
    public void tick() {
        SummonOrderData data = SummonOrderData.read(mob);
        switch (data.order()) {
            case STAY -> tickStay(data);
            case GOTO -> tickGoto(data);
            case GUARD -> tickGuard(data);
            default -> {
            }
        }
    }

    private void tickStay(SummonOrderData data) {
        BlockPos anchor = anchor(data);
        double arrive = SummonConfig.STAY_ARRIVE_RADIUS.get();
        if (mob.distanceToSqr(Vec3.atCenterOf(anchor)) > arrive * arrive) {
            recalc--;
            if (recalc <= 0 || mob.getNavigation().isDone()) {
                moveToAnchor(anchor);
                recalc = 10;
            }
        } else {
            mob.getNavigation().stop();
        }
    }

    private void tickGoto(SummonOrderData data) {
        BlockPos anchor = anchor(data);
        double arrive = SummonConfig.GOTO_ARRIVE_RADIUS.get();
        if (mob.distanceToSqr(Vec3.atCenterOf(anchor)) <= arrive * arrive) {
            SummonOrderData.order(SummonOrder.STAY, anchor, 0.0D).write(mob);
            mob.getNavigation().stop();
            return;
        }
        recalc--;
        if (recalc <= 0 || mob.getNavigation().isDone()) {
            moveToAnchor(anchor);
            recalc = 10;
        }
    }

    private void tickGuard(SummonOrderData data) {
        LivingEntity owner = SummonGoals.owner(mob);
        if (owner == null) {
            return;
        }
        double radius = data.radius() > 0.0D ? data.radius() : SummonConfig.GUARD_RADIUS.get();
        List<Mob> summons = SummonOrderService.ownedSummons(owner);
        Vec3 slot = SummonOrderService.guardSlot(mob, owner, radius, summons);
        if (mob.distanceToSqr(slot) > 4.0D) {
            recalc--;
            if (recalc <= 0 || mob.getNavigation().isDone()) {
                mob.getNavigation().moveTo(slot.x, slot.y, slot.z, 1.0D);
                recalc = 10;
            }
            return;
        }
        mob.getNavigation().stop();
        Vec3 outward = slot.subtract(owner.position());
        if (outward.lengthSqr() > 1.0E-4D) {
            Vec3 look = owner.position().add(outward.normalize().scale(4.0D));
            mob.getLookControl().setLookAt(look.x, owner.getEyeY(), look.z);
        }
    }

    private void moveToAnchor(BlockPos anchor) {
        mob.getNavigation().moveTo(anchor.getX() + 0.5D, anchor.getY(), anchor.getZ() + 0.5D, 1.0D);
    }

    private BlockPos anchor(SummonOrderData data) {
        return data.anchor() != null ? data.anchor() : mob.blockPosition();
    }
}
