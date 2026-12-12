package dev.sighmonk.bosses.end.phases;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import dev.sighmonk.bosses.end.RebornBossBridge;
import dev.sighmonk.bosses.end.RitualAnchors;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.AreaEffectCloud;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.projectile.DragonFireball;
import net.minecraft.world.level.levelgen.feature.SpikeFeature;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/** Builds the running attack for a table entry. */
final class DragonAttacks {
    static DragonAttack create(DragonAttackSpec spec) {
        return switch (spec.type()) {
            case DIVE -> new Dive(spec);
            case WING_BUFFET -> new WingBuffet(spec);
            case PERCH -> new Perch(spec);
            case BREATH_CONE -> new BreathCone(spec);
            case FIREBALL_VOLLEY -> new FireballVolley(spec);
            case LINE_BREATH -> new LineBreath(spec);
            case HAZARD_ZONES -> new HazardZones(spec);
            case BLINK -> new Blink(spec);
            case DEBUFF_PULSE -> new DebuffPulse(spec);
            case SUMMON_WAVE -> new SummonWave(spec);
            case MINION_SHIELD -> new MinionShield(spec);
            case MINION_DRAIN -> new MinionDrain(spec);
        };
    }

    private static Vec3 aimAt(LivingEntity target, double leadTicks) {
        return target.getEyePosition().add(target.getDeltaMovement().scale(leadTicks));
    }

    @Nullable
    private static LivingEntity target(DragonEncounter encounter) {
        LivingEntity target = encounter.boss().getTarget();
        return target != null && target.isAlive() ? target : null;
    }

    /**
     * The vanilla charge: fly at a point captured during the wind-up, so side-stepping while the
     * dragon roars is a dodge. Reuses the {@code DragonChargePlayerPhase} target-location model.
     */
    private static final class Dive extends DragonAttack {
        private Vec3 targetPoint = Vec3.ZERO;
        private int recovery;

        Dive(DragonAttackSpec spec) {
            super(spec);
        }

        @Override
        void onBegin(DragonEncounter encounter) {
            LivingEntity target = target(encounter);
            targetPoint = target == null
                    ? encounter.boss().position()
                    : aimAt(target, spec.doubleParam("leadTicks", 8.0D));
            encounter.clearDiveVictims();
            roar(encounter);
        }

        @Override
        void onTick(DragonEncounter encounter) {
            Mob boss = encounter.boss();
            if (recovery > 0) {
                recovery++;
                DragonFlight.steer(boss, boss.position().add(0.0D, 6.0D, 0.0D), spec.speed() * 0.6D);
                if (recovery > 12) {
                    finish();
                }
                return;
            }
            if (telegraphing()) {
                DragonFlight.hold(boss, boss.position());
                DragonFlight.face(boss, targetPoint);
                if (ticks() % 2 == 0) {
                    line(encounter.level(), boss.getEyePosition(), targetPoint, ParticleTypes.END_ROD, 24);
                }
                return;
            }

            DragonFlight.steer(boss, targetPoint, spec.speed());
            DragonFlight.face(boss, targetPoint);
            for (ServerPlayer player : playersNear(encounter, boss.position(), spec.radius())) {
                if (!encounter.canHit(player) || encounter.alreadyHit(player.getUUID())) {
                    continue;
                }
                if (player.position().distanceTo(boss.position()) > spec.radius()) {
                    continue;
                }
                player.hurt(encounter.damageSource(), encounter.damage(spec.damage()));
                Vec3 push = DragonFlight.horizontal(boss.position(), player.position()).scale(0.8D);
                player.push(push.x, 0.5D, push.z);
                player.hurtMarked = true;
            }

            boolean arrived = boss.position().distanceTo(targetPoint) < 3.5D;
            boolean stuck = boss.horizontalCollision || boss.verticalCollision;
            boolean spent = ticks() - spec.telegraphTicks() >= Math.max(spec.durationTicks(), 5);
            if (arrived || stuck || spent) {
                recovery = 1;
                sound(encounter.level(), boss.position(), SoundEvents.ENDER_DRAGON_FLAP, 4.0F, 0.9F);
            }
        }
    }

    /** Point-blank ring, the answer to standing under the dragon. */
    private static final class WingBuffet extends DragonAttack {
        WingBuffet(DragonAttackSpec spec) {
            super(spec);
        }

        @Override
        void onBegin(DragonEncounter encounter) {
        }

        @Override
        void onTick(DragonEncounter encounter) {
            Mob boss = encounter.boss();
            Vec3 center = boss.position();
            if (telegraphing()) {
                ring(encounter.level(), center, spec.radius() * (ticks() + 1) / (double) spec.telegraphTicks(),
                        ParticleTypes.SWEEP_ATTACK, 20);
                DragonFlight.hold(boss, center);
                return;
            }
            if (ticks() > spec.telegraphTicks()) {
                finish();
                return;
            }
            roar(encounter);
            ring(encounter.level(), center, spec.radius(), ParticleTypes.SWEEP_ATTACK, 32);
            hurtInSphere(encounter, center, spec.radius(), spec.damage(), 1.0D);
            for (ServerPlayer player : playersNear(encounter, center, spec.radius())) {
                if (encounter.canHit(player)) {
                    player.push(0.0D, 0.6D, 0.0D);
                    player.hurtMarked = true;
                }
            }
        }
    }

    /** The vanilla perch, on the centre island instead of the portal: land, tail sweep, take off. */
    private static final class Perch extends DragonAttack {
        private boolean landed;

        Perch(DragonAttackSpec spec) {
            super(spec);
        }

        @Override
        void onBegin(DragonEncounter encounter) {
        }

        @Override
        void onTick(DragonEncounter encounter) {
            Mob boss = encounter.boss();
            Vec3 perch = encounter.perchPoint();
            int arriveAt = spec.intParam("arriveTicks", 90);
            if (!landed && ticks() < arriveAt) {
                DragonFlight.steer(boss, perch, 0.85D);
                DragonFlight.face(boss, perch);
                if (boss.position().distanceTo(perch) < 3.0D) {
                    landed = true;
                    sound(encounter.level(), perch, SoundEvents.ENDER_DRAGON_FLAP, 4.0F, 0.7F);
                }
                return;
            }
            landed = true;
            DragonFlight.hold(boss, perch);
            if (ticks() % 20 == 0) {
                ring(encounter.level(), perch, spec.radius(), ParticleTypes.SWEEP_ATTACK, 24);
                sound(encounter.level(), perch, SoundEvents.ENDER_DRAGON_FLAP, 3.0F, 0.6F);
                hurtInSphere(encounter, perch, spec.radius(), spec.damage(), 0.8D);
            }
            if (ticks() > arriveAt + spec.durationTicks()) {
                finish();
            }
        }
    }

    /** The vanilla breath cone: a streaming {@code AreaEffectCloud} of dragon breath. */
    private static final class BreathCone extends DragonAttack {
        BreathCone(DragonAttackSpec spec) {
            super(spec);
        }

        @Override
        void onBegin(DragonEncounter encounter) {
            roar(encounter);
        }

        @Override
        void onTick(DragonEncounter encounter) {
            Mob boss = encounter.boss();
            LivingEntity target = target(encounter);
            if (target == null) {
                finish();
                return;
            }
            Vec3 eye = boss.getEyePosition();
            int streamTicks = Math.max(spec.durationTicks(), 10);
            if (telegraphing()) {
                line(encounter.level(), eye, target.getEyePosition(), ParticleTypes.DRAGON_BREATH, 30);
                return;
            }
            int elapsed = ticks() - spec.telegraphTicks();
            if (elapsed % 2 == 0 && elapsed < streamTicks) {
                Vec3 direction = target.getEyePosition().subtract(eye).normalize();
                Vec3 flat = DragonFlight.horizontal(Vec3.ZERO, direction);
                if (flat.lengthSqr() < 1.0E-4D) {
                    return;
                }
                int streams = Math.max(1, spec.intParam("streams", 3));
                double spread = spec.doubleParam("spreadDegrees", 12.0D);
                for (int i = 0; i < streams; i++) {
                    double offset = (i - (streams - 1) / 2.0D) * spread;
                    Vec3 turned = flat.yRot((float) Math.toRadians(offset));
                    Vec3 point = new Vec3(eye.x + turned.x * 5.0D, 0.0D, eye.z + turned.z * 5.0D);
                    double ground = groundY(encounter, point);
                    double y = ground < boss.getY() - 25.0D ? boss.getY() - 8.0D : ground;
                    breathCloud(encounter, new Vec3(point.x, y, point.z), (float) spec.radius(),
                            spec.intParam("cloudDuration", 80));
                }
            }
            if (elapsed >= streamTicks) {
                finish();
            }
        }
    }

    /** Ranger: fire a staggered volley of vanilla dragon fireballs, leading the target. */
    private static final class FireballVolley extends DragonAttack {
        private int fired;
        private int nextFire;
        private int count;

        FireballVolley(DragonAttackSpec spec) {
            super(spec);
        }

        @Override
        void onBegin(DragonEncounter encounter) {
            count = Math.max(1, spec.intParam("count", 3));
            nextFire = spec.telegraphTicks();
        }

        @Override
        void onTick(DragonEncounter encounter) {
            Mob boss = encounter.boss();
            LivingEntity target = target(encounter);
            if (target == null) {
                finish();
                return;
            }
            double radius = spec.doubleParam("strafeRadius", 24.0D);
            double angle = encounter.level().getGameTime() * 0.03D;
            Vec3 desired = encounter.clampToArena(new Vec3(target.getX() + Math.cos(angle) * radius,
                    encounter.clampY(target.getY() + spec.doubleParam("height", 10.0D)),
                    target.getZ() + Math.sin(angle) * radius));
            DragonFlight.steer(boss, desired, 0.55D);
            DragonFlight.face(boss, target);

            if (telegraphing()) {
                line(encounter.level(), boss.getEyePosition(), target.getEyePosition(),
                        ParticleTypes.DRAGON_BREATH, 30);
                return;
            }
            int interval = Math.max(2, spec.intParam("interval", 15));
            if (fired < count && ticks() >= nextFire) {
                fire(encounter, target);
                fired++;
                nextFire = ticks() + interval;
            }
            if (fired >= count && ticks() >= nextFire) {
                finish();
            }
        }

        private void fire(DragonEncounter encounter, LivingEntity target) {
            ServerLevel level = encounter.level();
            Mob boss = encounter.boss();
            Vec3 eye = boss.getEyePosition();
            Vec3 aim = aimAt(target, spec.doubleParam("leadTicks", 6.0D));
            Vec3 direction = aim.subtract(eye);
            if (direction.lengthSqr() < 1.0E-4D) {
                return;
            }
            double spread = spec.doubleParam("spread", 0.05D);
            direction = direction.normalize().add(
                    (level.random.nextDouble() - 0.5D) * spread,
                    (level.random.nextDouble() - 0.5D) * spread * 0.5D,
                    (level.random.nextDouble() - 0.5D) * spread).normalize();
            DragonFireball fireball = new DragonFireball(level, boss, direction);
            fireball.moveTo(eye.x, eye.y, eye.z, 0.0F, 0.0F);
            level.addFreshEntity(fireball);
            level.levelEvent(null, 1017, boss.blockPosition(), 0);
        }
    }

    /** Ranger signature: a straight lane of breath the player answers by moving sideways. */
    private static final class LineBreath extends DragonAttack {
        private Vec3 origin = Vec3.ZERO;
        private Vec3 direction = Vec3.ZERO;
        private boolean fired;

        LineBreath(DragonAttackSpec spec) {
            super(spec);
        }

        @Override
        void onBegin(DragonEncounter encounter) {
            Mob boss = encounter.boss();
            LivingEntity target = target(encounter);
            direction = target == null ? Vec3.ZERO : DragonFlight.horizontal(boss.getEyePosition(), target.position());
            origin = new Vec3(boss.getX(), groundY(encounter, boss.position()), boss.getZ());
            roar(encounter);
        }

        @Override
        void onTick(DragonEncounter encounter) {
            if (direction.lengthSqr() < 1.0E-4D) {
                finish();
                return;
            }
            double length = spec.doubleParam("length", 48.0D);
            if (telegraphing()) {
                for (double distance = 2.0D; distance <= length; distance += 3.0D) {
                    Vec3 point = origin.add(direction.scale(distance));
                    encounter.level().sendParticles(ParticleTypes.DRAGON_BREATH, point.x,
                            groundY(encounter, point) + 0.2D, point.z, 1, 0.1D, 0.0D, 0.1D, 0.0D);
                }
                return;
            }
            if (!fired) {
                fired = true;
                layClouds(encounter, length);
                sound(encounter.level(), encounter.boss().position(), SoundEvents.ENDER_DRAGON_SHOOT, 5.0F, 0.8F);
            }
            if ((ticks() - spec.telegraphTicks()) % 10 == 0) {
                hurtAlongLine(encounter, length);
            }
            if (ticks() > spec.telegraphTicks() + Math.max(spec.durationTicks(), 20)) {
                finish();
            }
        }

        private void layClouds(DragonEncounter encounter, double length) {
            double step = Math.max(2.0D, spec.intParam("step", 4));
            for (double distance = 2.0D; distance <= length; distance += step) {
                Vec3 point = origin.add(direction.scale(distance));
                breathCloud(encounter, new Vec3(point.x, groundY(encounter, point), point.z),
                        (float) spec.radius(), spec.intParam("cloudDuration", 120));
            }
        }

        private void hurtAlongLine(DragonEncounter encounter, double length) {
            double width = spec.doubleParam("width", 2.0D);
            for (ServerPlayer player : encounter.level().players()) {
                if (!encounter.canHit(player)) {
                    continue;
                }
                Vec3 offset = player.position().subtract(origin);
                double along = offset.dot(direction);
                if (along < 0.0D || along > length) {
                    continue;
                }
                Vec3 perpendicular = offset.subtract(direction.scale(along));
                if (Math.abs(perpendicular.y) > 5.0D || perpendicular.horizontalDistance() > width) {
                    continue;
                }
                player.hurt(encounter.damageSource(), encounter.damage(spec.damage()));
            }
        }
    }

    /** Mage signature: several circles the player has to leave before they erupt. */
    private static final class HazardZones extends DragonAttack {
        private final List<Vec3> zones = new ArrayList<>();
        private boolean fired;

        HazardZones(DragonAttackSpec spec) {
            super(spec);
        }

        @Override
        void onBegin(DragonEncounter encounter) {
            Mob boss = encounter.boss();
            LivingEntity target = target(encounter);
            Vec3 base = target == null ? boss.position() : target.position();
            int count = Math.max(1, spec.intParam("count", 4));
            double spread = spec.doubleParam("spread", 9.0D);
            for (int i = 0; i < count; i++) {
                double angle = encounter.level().random.nextDouble() * Math.PI * 2.0D;
                double distance = i == 0 ? 0.0D : 2.0D + encounter.level().random.nextDouble() * spread;
                Vec3 point = base.add(Math.cos(angle) * distance, 0.0D, Math.sin(angle) * distance);
                zones.add(new Vec3(point.x, groundY(encounter, point), point.z));
            }
            sound(encounter.level(), boss.position(), SoundEvents.EVOKER_PREPARE_ATTACK, 4.0F, 0.7F);
        }

        @Override
        void onTick(DragonEncounter encounter) {
            if (telegraphing()) {
                double progress = (ticks() + 1) / (double) spec.telegraphTicks();
                for (Vec3 zone : zones) {
                    ring(encounter.level(), zone.add(0.0D, 0.1D, 0.0D), spec.radius() * progress,
                            ParticleTypes.SOUL_FIRE_FLAME, 16);
                }
                return;
            }
            if (fired) {
                finish();
                return;
            }
            fired = true;
            int duration = spec.intParam("cloudDuration", 120);
            for (Vec3 zone : zones) {
                AreaEffectCloud cloud = breathCloud(encounter, zone, (float) spec.radius(), duration);
                cloud.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN,
                        spec.intParam("slowTicks", 60), 1));
                encounter.level().sendParticles(ParticleTypes.EXPLOSION_EMITTER, zone.x, zone.y + 0.5D,
                        zone.z, 1, 0.0D, 0.0D, 0.0D, 0.0D);
                sound(encounter.level(), zone, SoundEvents.EVOKER_CAST_SPELL, 3.0F, 0.8F);
            }
            finish();
        }
    }

    /** Mage: teleport to a spike top or behind the target, breaking the melee press. */
    private static final class Blink extends DragonAttack {
        private boolean fired;

        Blink(DragonAttackSpec spec) {
            super(spec);
        }

        @Override
        void onBegin(DragonEncounter encounter) {
        }

        @Override
        void onTick(DragonEncounter encounter) {
            Mob boss = encounter.boss();
            if (telegraphing()) {
                ring(encounter.level(), boss.position(), 4.0D * (ticks() + 1) / (double) spec.telegraphTicks(),
                        ParticleTypes.PORTAL, 20);
                DragonFlight.hold(boss, boss.position());
                return;
            }
            if (fired) {
                finish();
                return;
            }
            fired = true;
            Vec3 from = boss.position();
            Vec3 to = destination(encounter);
            encounter.level().sendParticles(ParticleTypes.PORTAL, from.x, from.y + 2.0D, from.z, 60,
                    1.5D, 1.5D, 1.5D, 0.3D);
            boss.teleportTo(to.x, to.y, to.z);
            boss.setDeltaMovement(Vec3.ZERO);
            encounter.level().sendParticles(ParticleTypes.REVERSE_PORTAL, to.x, to.y + 2.0D, to.z, 60,
                    1.5D, 1.5D, 1.5D, 0.3D);
            sound(encounter.level(), from, SoundEvents.ENDERMAN_TELEPORT, 4.0F, 0.6F);
            sound(encounter.level(), to, SoundEvents.ENDERMAN_TELEPORT, 4.0F, 1.2F);
            finish();
        }

        private Vec3 destination(DragonEncounter encounter) {
            List<SpikeFeature.EndSpike> spikes = SpikeFeature.getSpikesForLevel(encounter.level());
            if (!spikes.isEmpty() && encounter.level().random.nextBoolean()) {
                BlockPos top = RitualAnchors.towerTop(spikes.get(encounter.level().random.nextInt(spikes.size())));
                return new Vec3(top.getX() + 0.5D, top.getY() + 6.0D, top.getZ() + 0.5D);
            }
            LivingEntity target = target(encounter);
            Vec3 center = target == null ? encounter.boss().position() : target.position();
            double angle = encounter.level().random.nextDouble() * Math.PI * 2.0D;
            double distance = spec.doubleParam("distance", 18.0D);
            return encounter.clampToArena(new Vec3(center.x + Math.cos(angle) * distance,
                    center.y + spec.doubleParam("height", 9.0D), center.z + Math.sin(angle) * distance));
        }
    }

    /** Mage: a ring of darkness, slowness and weakness applied once the telegraph completes. */
    private static final class DebuffPulse extends DragonAttack {
        private boolean fired;

        DebuffPulse(DragonAttackSpec spec) {
            super(spec);
        }

        @Override
        void onBegin(DragonEncounter encounter) {
        }

        @Override
        void onTick(DragonEncounter encounter) {
            Mob boss = encounter.boss();
            if (telegraphing()) {
                double progress = (ticks() + 1) / (double) spec.telegraphTicks();
                ring(encounter.level(), boss.position(), spec.radius() * progress, ParticleTypes.SQUID_INK, 28);
                return;
            }
            if (fired) {
                finish();
                return;
            }
            fired = true;
            roar(encounter);
            ring(encounter.level(), boss.position(), spec.radius(), ParticleTypes.SQUID_INK, 48);
            int duration = spec.intParam("effectTicks", 120);
            for (ServerPlayer player : playersNear(encounter, boss.position(), spec.radius())) {
                if (!encounter.canHit(player)
                        || player.position().distanceTo(boss.position()) > spec.radius()) {
                    continue;
                }
                player.addEffect(new MobEffectInstance(MobEffects.DARKNESS, duration, 0), boss);
                player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, duration, 1), boss);
                player.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, duration, 0), boss);
                player.hurt(encounter.damageSource(), encounter.damage(spec.damage()));
            }
            finish();
        }
    }

    /** Summoner: spawn a data-driven wave of minions and register them with Fiw Bosses. */
    private static final class SummonWave extends DragonAttack {
        private boolean fired;

        SummonWave(DragonAttackSpec spec) {
            super(spec);
        }

        @Override
        void onBegin(DragonEncounter encounter) {
        }

        @Override
        void onTick(DragonEncounter encounter) {
            Mob boss = encounter.boss();
            if (telegraphing()) {
                double progress = (ticks() + 1) / (double) spec.telegraphTicks();
                ring(encounter.level(), boss.position(), spec.radius() * progress, ParticleTypes.ENCHANT, 24);
                return;
            }
            if (fired) {
                finish();
                return;
            }
            fired = true;
            summon(encounter);
            finish();
        }

        private void summon(DragonEncounter encounter) {
            ServerLevel level = encounter.level();
            Mob boss = encounter.boss();
            int room = spec.intParam("maxAlive", 8) - encounter.minionsAlive();
            if (room <= 0) {
                return;
            }
            JsonArray entries = spec.params().has("entities")
                    ? spec.params().getAsJsonArray("entities") : new JsonArray();
            for (JsonElement element : entries) {
                JsonObject entry = element.getAsJsonObject();
                ResourceLocation id = ResourceLocation.tryParse(entry.get("id").getAsString());
                if (id == null) {
                    continue;
                }
                EntityType<?> type = BuiltInRegistries.ENTITY_TYPE.getOptional(id).orElse(null);
                if (type == null) {
                    continue;
                }
                int count = entry.has("count") ? entry.get("count").getAsInt() : 1;
                for (int i = 0; i < count && room > 0; i++) {
                    Entity entity = type.create(level);
                    if (entity == null) {
                        break;
                    }
                    Vec3 point = spawnPoint(encounter);
                    entity.moveTo(point.x, point.y, point.z, level.random.nextFloat() * 360.0F, 0.0F);
                    if (entity instanceof Mob minion && boss.getTarget() != null) {
                        minion.setTarget(boss.getTarget());
                    }
                    level.addFreshEntity(entity);
                    encounter.addMinion(entity);
                    level.sendParticles(ParticleTypes.PORTAL, point.x, point.y + 1.0D, point.z, 20,
                            0.6D, 0.8D, 0.6D, 0.2D);
                    room--;
                }
            }
            roar(encounter);
            summonMessage(encounter);
        }

        private Vec3 spawnPoint(DragonEncounter encounter) {
            Mob boss = encounter.boss();
            double angle = encounter.level().random.nextDouble() * Math.PI * 2.0D;
            double distance = 3.0D + encounter.level().random.nextDouble() * Math.max(1.0D, spec.radius() - 3.0D);
            Vec3 point = boss.position().add(Math.cos(angle) * distance, 0.0D, Math.sin(angle) * distance);
            return new Vec3(point.x, groundY(encounter, point), point.z);
        }

        private void summonMessage(DragonEncounter encounter) {
            String key = spec.stringParam("message", "");
            if (key.isBlank()) {
                return;
            }
            var message = net.minecraft.network.chat.Component.translatable(key);
            for (ServerPlayer player : encounter.level().players()) {
                if (player.distanceToSqr(encounter.boss()) <= 64.0D * 64.0D) {
                    player.sendSystemMessage(message);
                }
            }
        }
    }

    /** Summoner: damage reduction while minions are alive. */
    private static final class MinionShield extends DragonAttack {
        MinionShield(DragonAttackSpec spec) {
            super(spec);
        }

        @Override
        void onBegin(DragonEncounter encounter) {
            RebornBossBridge.setDamageReduction(encounter.boss(), (float) spec.doubleParam("reduction", 0.5D));
            roar(encounter);
        }

        @Override
        void onTick(DragonEncounter encounter) {
            int alive = encounter.minionsAlive();
            if (alive < spec.intParam("minAlive", 2) || ticks() >= spec.durationTicks()) {
                finish();
                return;
            }
            DragonFlight.hold(encounter.boss(), encounter.boss().position());
            if (ticks() % 4 == 0) {
                ring(encounter.level(), encounter.boss().position(), 5.5D, ParticleTypes.END_ROD, 20);
            }
        }

        @Override
        void onEnd(DragonEncounter encounter) {
            RebornBossBridge.setDamageReduction(encounter.boss(), 0.0F);
        }
    }

    /** Summoner: heal from the minions that are still alive, telegraphed by beams to the dragon. */
    private static final class MinionDrain extends DragonAttack {
        private boolean fired;

        MinionDrain(DragonAttackSpec spec) {
            super(spec);
        }

        @Override
        void onBegin(DragonEncounter encounter) {
        }

        @Override
        void onTick(DragonEncounter encounter) {
            Mob boss = encounter.boss();
            if (telegraphing()) {
                for (Entity minion : encounter.minionEntities()) {
                    line(encounter.level(), minion.position().add(0.0D, 1.0D, 0.0D), boss.position(),
                            ParticleTypes.END_ROD, 12);
                }
                DragonFlight.hold(boss, boss.position());
                return;
            }
            if (fired) {
                finish();
                return;
            }
            fired = true;
            int alive = encounter.minionsAlive();
            if (alive > 0) {
                double heal = spec.doubleParam("healPerMinion", 10.0D) * alive * encounter.tierScale();
                boss.heal((float) Math.min(heal, boss.getMaxHealth() - boss.getHealth()));
                sound(encounter.level(), boss.position(), SoundEvents.EVOKER_CAST_SPELL, 4.0F, 1.4F);
                ring(encounter.level(), boss.position(), 5.0D, ParticleTypes.ENCHANT, 28);
            }
            finish();
        }
    }

    private DragonAttacks() {
    }
}
