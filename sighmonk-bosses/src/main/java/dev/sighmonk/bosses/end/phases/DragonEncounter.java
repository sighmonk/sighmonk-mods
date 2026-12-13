package dev.sighmonk.bosses.end.phases;

import com.mojang.logging.LogUtils;
import dev.sighmonk.bosses.end.DragonPhasePayload;
import dev.sighmonk.bosses.end.RebornBossBridge;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.WrappedGoal;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;

/**
 * The four class phases of the reborn dragon. It keeps Fiw Bosses in charge of health, the boss bar,
 * loot and death, and replaces only the ability list and the hover movement with the phase table from
 * {@code dragon_phases.json}.
 */
public final class DragonEncounter {
    private static final Logger LOGGER = LogUtils.getLogger();
    /** Fiw Bosses adds its config abilities at priorities 1 to 5; those are the goals we supersede. */
    private static final int FIRST_ABILITY_PRIORITY = 1;
    private static final int LAST_ABILITY_PRIORITY = 5;
    private static final double TRANSITION_RADIUS = 64.0D;

    @Nullable
    private static DragonEncounter current;

    private final ServerLevel level;
    private final Map<String, Long> readyAt = new HashMap<>();
    private final List<UUID> minions = new ArrayList<>();
    private final Set<UUID> diveVictims = new HashSet<>();

    @Nullable
    private UUID bossId;
    @Nullable
    private Mob boss;
    @Nullable
    private DragonPhaseSpec phase;
    @Nullable
    private DragonAttack attack;
    private boolean started;
    private long lastMinionScan;
    private int minionsAlive;

    private DragonEncounter(ServerLevel level) {
        this.level = level;
    }

    /** Called once per server tick from the ritual tick hook. */
    public static void tick(ServerLevel level) {
        if (current != null && current.level != level) {
            current = null;
        }
        if (current == null) {
            current = new DragonEncounter(level);
        }
        current.tick();
    }

    private void tick() {
        DragonPhaseTable table = DragonPhaseTable.get();
        if (table == null) {
            return;
        }

        Mob mob = resolveBoss();
        if (mob == null) {
            forget();
            return;
        }
        if (!RebornBossBridge.isActive(mob)) {
            return;
        }
        if (!started) {
            begin(mob, table);
        }

        holdGoal(mob);
        updatePhase(mob, table);
        if (started && level.getGameTime() % 20L == 0L) {
            syncPhase();
        }
        if (mob.getTarget() == null) {
            mob.setTarget(nearestPlayer(mob));
        }

        if (attack != null) {
            attack.tick(this);
            if (attack.isFinished()) {
                finishAttack();
            }
            return;
        }

        DragonAttackSpec next = choose(mob);
        if (next == null) {
            stance(mob);
        } else {
            startAttack(mob, next);
        }
    }

    private void begin(Mob mob, DragonPhaseTable table) {
        started = true;
        bossId = mob.getUUID();
        boss = mob;
        mob.setNoGravity(true);
        mob.setTarget(nearestPlayer(mob));
        phase = table.phaseFor(healthFraction(mob));
        primePhase(phase);
        syncPhase();
        LOGGER.info("Dragon phases: the fight starts in phase '{}' with {}/{} health", phase.id(),
                Math.round(mob.getHealth()), Math.round(mob.getMaxHealth()));
    }

    /**
     * Holds back the classes that do not lead the phase, so the first thing a player sees is the
     * phase's own identity rather than a random summon.
     */
    private void primePhase(DragonPhaseSpec spec) {
        long now = level.getGameTime();
        for (DragonAttackSpec attack : spec.attacks()) {
            if (attack.type().school() != spec.lead()) {
                readyAt.put(attack.id(), now + 120L);
            }
        }
    }

    @Nullable
    private Mob resolveBoss() {
        if (bossId != null) {
            Entity cached = level.getEntity(bossId);
            if (cached instanceof Mob mob && mob.isAlive() && RebornBossBridge.isReborn(mob)) {
                return mob;
            }
        }
        if (level.getGameTime() % 20L != 0L) {
            return null;
        }
        Entity found = RebornBossBridge.findAlive(level);
        if (found instanceof Mob mob) {
            bossId = mob.getUUID();
            boss = mob;
            return mob;
        }
        return null;
    }

    private void forget() {
        if (bossId != null) {
            LOGGER.info("Dragon phases: the reborn dragon is gone, clearing the encounter");
        }
        started = false;
        bossId = null;
        boss = null;
        phase = null;
        attack = null;
        readyAt.clear();
        minions.clear();
        minionsAlive = 0;
    }

    /**
     * Keeps the hold goal installed and Fiw Bosses' own ability goals out of the selector. Fiw
     * rebuilds its goals on every phase transition, so this runs every tick and is cheap.
     */
    private void holdGoal(Mob mob) {
        boolean present = false;
        List<Goal> superseded = new ArrayList<>();
        for (WrappedGoal wrapped : mob.goalSelector.getAvailableGoals()) {
            Goal goal = wrapped.getGoal();
            if (goal instanceof DragonHoldGoal) {
                present = true;
            } else if (wrapped.getPriority() >= FIRST_ABILITY_PRIORITY
                    && wrapped.getPriority() <= LAST_ABILITY_PRIORITY) {
                superseded.add(goal);
            }
        }
        for (Goal goal : superseded) {
            mob.goalSelector.removeGoal(goal);
        }
        if (!superseded.isEmpty()) {
            LOGGER.info("Dragon phases: {} Fiw ability goals superseded by the phase table", superseded.size());
        }
        if (!present) {
            mob.goalSelector.addGoal(0, new DragonHoldGoal());
        }
    }

    private void updatePhase(Mob mob, DragonPhaseTable table) {
        DragonPhaseSpec next = table.phaseFor(healthFraction(mob));
        if (phase != null && phase.id().equals(next.id())) {
            return;
        }
        boolean first = phase == null;
        phase = next;
        if (first) {
            return;
        }
        if (attack != null) {
            attack.end(this);
            attack = null;
        }
        long now = level.getGameTime();
        readyAt.replaceAll((id, ready) -> Math.max(now, ready - 60L));
        primePhase(next);
        announce(next);
        Vec3 center = mob.position();
        level.sendParticles(ParticleTypes.EXPLOSION_EMITTER, center.x, center.y, center.z, 2, 1.5D, 1.5D, 1.5D, 0.0D);
        DragonAttack.ring(level, center, 4.0D, ParticleTypes.END_ROD, 24);
        DragonAttack.sound(level, center, SoundEvents.ENDER_DRAGON_GROWL, 5.0F, 0.7F);
        syncPhase();
        LOGGER.info("Dragon phases: phase '{}' at {}/{} health", next.id(), Math.round(mob.getHealth()),
                Math.round(mob.getMaxHealth()));
    }

    /** Pushes the current phase and thresholds to every player so the client bar stays in sync. */
    private void syncPhase() {
        if (boss == null) {
            return;
        }
        DragonPhaseTable table = DragonPhaseTable.get();
        if (table == null || table.phases().isEmpty()) {
            return;
        }
        int index = phase == null ? 0 : table.indexOf(phase);
        List<DragonPhasePayload.Phase> phases = table.phases().stream()
                .map(spec -> new DragonPhasePayload.Phase(spec.startsAt(), spec.nameKey()))
                .toList();
        DragonPhasePayload payload = new DragonPhasePayload(boss.getId(), Math.max(0, index), phases);
        for (ServerPlayer player : level.players()) {
            if (player.connection != null) {
                PacketDistributor.sendToPlayer(player, payload);
            }
        }
    }

    private void announce(DragonPhaseSpec spec) {
        if (spec.transitionMessageKey().isBlank()) {
            return;
        }
        Component message = Component.translatable(spec.transitionMessageKey());
        Vec3 center = boss == null ? Vec3.ZERO : boss.position();
        for (ServerPlayer player : level.players()) {
            if (player.distanceToSqr(center) <= TRANSITION_RADIUS * TRANSITION_RADIUS) {
                player.sendSystemMessage(message);
            }
        }
    }

    @Nullable
    private DragonAttackSpec choose(Mob mob) {
        if (phase == null) {
            return null;
        }
        long now = level.getGameTime();
        List<DragonAttackSpec> ready = new ArrayList<>();
        int totalWeight = 0;
        for (DragonAttackSpec spec : phase.attacks()) {
            if (readyAt.getOrDefault(spec.id(), 0L) > now || !canStart(mob, spec)) {
                continue;
            }
            ready.add(spec);
            totalWeight += spec.weight();
        }
        if (ready.isEmpty()) {
            return null;
        }
        int roll = level.random.nextInt(totalWeight);
        for (DragonAttackSpec spec : ready) {
            roll -= spec.weight();
            if (roll < 0) {
                return spec;
            }
        }
        return ready.get(ready.size() - 1);
    }

    private boolean canStart(Mob mob, DragonAttackSpec spec) {
        LivingEntity target = mob.getTarget();
        switch (spec.type()) {
            case WING_BUFFET -> {
                return target != null && target.distanceToSqr(mob) <= spec.radius() * spec.radius();
            }
            case PERCH -> {
                return target != null && target.distanceToSqr(perchPoint()) <= 40.0D * 40.0D;
            }
            case SUMMON_WAVE -> {
                return minionsAlive() < spec.intParam("maxAlive", 8);
            }
            case MINION_SHIELD -> {
                return minionsAlive() >= spec.intParam("minAlive", 2);
            }
            case MINION_DRAIN -> {
                return minionsAlive() > 0 && mob.getHealth() < mob.getMaxHealth() - 1.0F;
            }
            default -> {
                return target != null;
            }
        }
    }

    private void startAttack(Mob mob, DragonAttackSpec spec) {
        attack = DragonAttacks.create(spec);
        diveVictims.clear();
        attack.begin(this);
    }

    private void finishAttack() {
        if (attack == null) {
            return;
        }
        attack.end(this);
        readyAt.put(attack.spec.id(), level.getGameTime() + attack.spec.cooldownTicks());
        attack = null;
    }

    /** Circle the player at the phase's preferred distance and height between attacks. */
    private void stance(Mob mob) {
        if (phase == null) {
            return;
        }
        LivingEntity target = mob.getTarget();
        Vec3 center = target != null ? target.position() : perchPoint();
        double angle = level.getGameTime() * 0.012D + (phase.startsAt() * 7.0D);
        double radius = phase.stanceRadius();
        double y = clampY(center.y + phase.stanceHeight());
        Vec3 desired = clampToArena(new Vec3(center.x + Math.cos(angle) * radius, y,
                center.z + Math.sin(angle) * radius));
        DragonFlight.steer(mob, desired, phase.stanceSpeed());
        if (target != null) {
            DragonFlight.face(mob, target);
        }
    }

    private static double healthFraction(Mob mob) {
        return mob.getMaxHealth() <= 0.0F ? 1.0D : mob.getHealth() / mob.getMaxHealth();
    }

    // --- shared state for the attacks -------------------------------------------------------

    ServerLevel level() {
        return level;
    }

    Mob boss() {
        if (boss == null) {
            throw new IllegalStateException("dragon encounter has no boss");
        }
        return boss;
    }

    DamageSource damageSource() {
        return boss().damageSources().mobAttack(boss());
    }

    float damage(double base) {
        return (float) (base * tierScale());
    }

    double tierScale() {
        int tier = boss == null ? 0 : RebornBossBridge.variantTier(boss);
        return 1.0D + 0.08D * Math.max(0, tier - 1);
    }

    boolean canHit(ServerPlayer player) {
        return player.isAlive() && !player.isCreative() && !player.isSpectator();
    }

    boolean alreadyHit(UUID player) {
        return !diveVictims.add(player);
    }

    void clearDiveVictims() {
        diveVictims.clear();
    }

    Vec3 perchPoint() {
        DragonPhaseTable table = DragonPhaseTable.get();
        int y = table == null ? 78 : table.perchY();
        return new Vec3(0.5D, y, 0.5D);
    }

    Vec3 clampToArena(Vec3 point) {
        DragonPhaseTable table = DragonPhaseTable.get();
        double radius = table == null ? 72.0D : table.arenaRadius();
        double flat = Math.sqrt(point.x * point.x + point.z * point.z);
        double x = point.x;
        double z = point.z;
        if (flat > radius) {
            x = point.x / flat * radius;
            z = point.z / flat * radius;
        }
        return new Vec3(x, clampY(point.y), z);
    }

    double clampY(double y) {
        DragonPhaseTable table = DragonPhaseTable.get();
        double min = table == null ? 52.0D : table.arenaMinY();
        double max = table == null ? 132.0D : table.arenaMaxY();
        return Math.max(min, Math.min(max, y));
    }

    @Nullable
    private ServerPlayer nearestPlayer(Mob mob) {
        ServerPlayer nearest = null;
        double best = Double.MAX_VALUE;
        for (ServerPlayer player : level.players()) {
            if (!canHit(player)) {
                continue;
            }
            double distance = player.distanceToSqr(mob);
            if (distance < best) {
                best = distance;
                nearest = player;
            }
        }
        return nearest;
    }

    void addMinion(Entity entity) {
        minions.add(entity.getUUID());
        minionsAlive = (int) minions.stream().filter(id -> {
            Entity found = level.getEntity(id);
            return found != null && found.isAlive();
        }).count();
        lastMinionScan = level.getGameTime();
        if (boss != null) {
            RebornBossBridge.registerMinion(boss, entity.getUUID());
        }
    }

    int minionsAlive() {
        long now = level.getGameTime();
        if (now - lastMinionScan >= 10L) {
            lastMinionScan = now;
            minions.removeIf(id -> {
                Entity found = level.getEntity(id);
                return found == null || !found.isAlive();
            });
            minionsAlive = minions.size();
        }
        return minionsAlive;
    }

    List<Entity> minionEntities() {
        List<Entity> entities = new ArrayList<>();
        for (UUID id : List.copyOf(minions)) {
            Entity found = level.getEntity(id);
            if (found != null && found.isAlive()) {
                entities.add(found);
            }
        }
        return entities;
    }
}
