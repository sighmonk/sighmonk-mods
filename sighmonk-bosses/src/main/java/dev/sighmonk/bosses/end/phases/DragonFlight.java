package dev.sighmonk.bosses.end.phases;

import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.Vec3;

/**
 * Movement primitives for a flying mob that vanilla {@code EnderDragon} also uses: steer with the
 * delta movement instead of a path, and bank the look control onto the flight target.
 */
final class DragonFlight {
    private static final double DRAG = 0.72D;
    private static final double MAX_STEP = 1.8D;

    static void steer(Mob mob, Vec3 target, double speed) {
        Vec3 offset = target.subtract(mob.position());
        double distance = offset.length();
        Vec3 desired = distance < 0.05D
                ? Vec3.ZERO
                : offset.scale(Math.min(Math.min(speed, distance * 0.25D), MAX_STEP) / distance);
        Vec3 movement = mob.getDeltaMovement().scale(DRAG).add(desired);
        net.minecraft.world.phys.AABB moved = mob.getBoundingBox().move(movement);
        if (mob.level().noCollision(mob, moved)) {
            mob.setDeltaMovement(movement);
        } else {
            mob.setDeltaMovement(0.0D, Math.max(0.05D, desired.y), 0.0D);
        }
        mob.hurtMarked = true;
    }

    static void hold(Mob mob, Vec3 point) {
        Vec3 offset = point.subtract(mob.position());
        mob.setDeltaMovement(mob.getDeltaMovement().scale(DRAG).add(offset.scale(0.05D)));
        mob.hurtMarked = true;
    }

    static void face(Mob mob, Vec3 point) {
        mob.getLookControl().setLookAt(point.x, point.y, point.z, 30.0F, 30.0F);
    }

    static void face(Mob mob, net.minecraft.world.entity.Entity entity) {
        mob.getLookControl().setLookAt(entity, 30.0F, 30.0F);
    }

    static Vec3 horizontal(Vec3 from, Vec3 to) {
        Vec3 flat = new Vec3(to.x - from.x, 0.0D, to.z - from.z);
        return flat.lengthSqr() < 1.0E-4D ? Vec3.ZERO : flat.normalize();
    }

    private DragonFlight() {
    }
}
