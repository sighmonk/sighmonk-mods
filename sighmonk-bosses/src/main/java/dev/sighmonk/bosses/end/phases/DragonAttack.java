package dev.sighmonk.bosses.end.phases;

import java.util.List;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.AreaEffectCloud;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * One running attack. The encounter owns the timing (telegraph, then effect); subclasses only react
 * to being started and to the tick counter, which keeps the dodge windows honest and easy to read.
 */
abstract class DragonAttack {
    protected final DragonAttackSpec spec;

    private int ticks;
    private boolean finished;

    DragonAttack(DragonAttackSpec spec) {
        this.spec = spec;
    }

    final void begin(DragonEncounter encounter) {
        onBegin(encounter);
    }

    final void tick(DragonEncounter encounter) {
        if (finished) {
            return;
        }
        onTick(encounter);
        ticks++;
        if (ticks > spec.telegraphTicks() + Math.max(spec.durationTicks(), 1) + 120) {
            // A safety net: an attack can never lock the fight.
            finished = true;
        }
    }

    final void end(DragonEncounter encounter) {
        if (!finished) {
            finished = true;
        }
        onEnd(encounter);
    }

    final int ticks() {
        return ticks;
    }

    final boolean isFinished() {
        return finished;
    }

    final void finish() {
        finished = true;
    }

    /** True while the wind-up is still running, which is the window a player reads and answers. */
    final boolean telegraphing() {
        return ticks < spec.telegraphTicks();
    }

    abstract void onBegin(DragonEncounter encounter);

    abstract void onTick(DragonEncounter encounter);

    void onEnd(DragonEncounter encounter) {
    }

    // Shared building blocks, all modelled on the vanilla dragon phases.

    static void hurtInSphere(DragonEncounter encounter, Vec3 center, double radius, double damage,
            double knockback) {
        ServerLevel level = encounter.level();
        AABB box = AABB.ofSize(center, radius * 2.0D, radius * 2.0D, radius * 2.0D);
        for (ServerPlayer player : level.getEntitiesOfClass(ServerPlayer.class, box)) {
            if (!encounter.canHit(player) || player.position().distanceToSqr(center) > radius * radius) {
                continue;
            }
            player.hurt(encounter.damageSource(), encounter.damage(damage));
            if (knockback > 0.0D) {
                Vec3 push = player.position().subtract(center);
                if (push.lengthSqr() < 1.0E-4D) {
                    push = Vec3.ZERO;
                } else {
                    push = push.normalize().scale(knockback);
                }
                player.push(push.x, 0.4D * knockback, push.z);
                player.hurtMarked = true;
            }
        }
    }

    /** The vanilla dragon breath cloud: dragon breath particles plus the instant harm effect. */
    static AreaEffectCloud breathCloud(DragonEncounter encounter, Vec3 position, float radius, int duration) {
        ServerLevel level = encounter.level();
        AreaEffectCloud cloud = new AreaEffectCloud(level, position.x, position.y, position.z);
        cloud.setOwner(encounter.boss());
        cloud.setParticle(ParticleTypes.DRAGON_BREATH);
        cloud.setRadius(radius);
        cloud.setDuration(duration);
        cloud.setRadiusPerTick(-radius / (float) duration / 2.0F);
        cloud.addEffect(new MobEffectInstance(MobEffects.HARM));
        level.addFreshEntity(cloud);
        return cloud;
    }

    static void ring(ServerLevel level, Vec3 center, double radius, ParticleOptions particle, int points) {
        for (int i = 0; i < points; i++) {
            double angle = Math.PI * 2.0D * i / points;
            level.sendParticles(particle, center.x + Math.cos(angle) * radius, center.y,
                    center.z + Math.sin(angle) * radius, 1, 0.0D, 0.0D, 0.0D, 0.0D);
        }
    }

    static void line(ServerLevel level, Vec3 from, Vec3 to, ParticleOptions particle, int points) {
        Vec3 delta = to.subtract(from);
        for (int i = 0; i <= points; i++) {
            Vec3 point = from.add(delta.scale(i / (double) points));
            level.sendParticles(particle, point.x, point.y, point.z, 1, 0.05D, 0.05D, 0.05D, 0.0D);
        }
    }

    static void sound(ServerLevel level, Vec3 position, SoundEvent event, float volume, float pitch) {
        level.playSound(null, position.x, position.y, position.z, event, SoundSource.HOSTILE, volume, pitch);
    }

    static void roar(DragonEncounter encounter) {
        sound(encounter.level(), encounter.boss().position(), SoundEvents.ENDER_DRAGON_GROWL, 4.0F, 0.8F);
    }

    /** Ground height under a point, used so hazards sit on the island instead of in the air. */
    static double groundY(DragonEncounter encounter, Vec3 position) {
        return encounter.level().getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                net.minecraft.util.Mth.floor(position.x), net.minecraft.util.Mth.floor(position.z)) + 0.5D;
    }

    static List<ServerPlayer> playersNear(DragonEncounter encounter, Vec3 center, double radius) {
        return encounter.level().getEntitiesOfClass(ServerPlayer.class,
                AABB.ofSize(center, radius * 2.0D, radius * 2.0D, radius * 2.0D));
    }
}
