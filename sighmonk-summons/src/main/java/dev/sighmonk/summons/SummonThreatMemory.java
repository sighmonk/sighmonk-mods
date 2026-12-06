package dev.sighmonk.summons;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

/**
 * Short-lived server-side memory of who attacked whom, shared by follow focus and guard
 * retaliation. Entries expire through the config timeouts and are pruned once the maps grow.
 */
public final class SummonThreatMemory {
    private static final int PRUNE_THRESHOLD = 1024;
    private static final long PRUNE_AGE_TICKS = 1200L;
    private static final Map<UUID, Attack> ATTACKS = new ConcurrentHashMap<>();
    private static final Map<UUID, Attack> HURTS = new ConcurrentHashMap<>();

    private record Attack(UUID targetId, ServerLevel level, long tick) {
    }

    public static void recordAttack(LivingEntity attacker, Entity target) {
        if (!(target instanceof LivingEntity) || !(attacker.level() instanceof ServerLevel level)) {
            return;
        }
        pruneIfNeeded(level);
        ATTACKS.put(attacker.getUUID(), new Attack(target.getUUID(), level, level.getGameTime()));
    }

    public static void recordHurt(LivingEntity victim, Entity attacker) {
        if (!(attacker instanceof LivingEntity) || !(victim.level() instanceof ServerLevel level)) {
            return;
        }
        pruneIfNeeded(level);
        HURTS.put(victim.getUUID(), new Attack(attacker.getUUID(), level, level.getGameTime()));
    }

    public static @Nullable LivingEntity recentAttack(LivingEntity owner, int timeoutTicks) {
        return resolve(ATTACKS.get(owner.getUUID()), owner.level(), timeoutTicks);
    }

    public static @Nullable LivingEntity recentAttacker(LivingEntity victim, int timeoutTicks) {
        return resolve(HURTS.get(victim.getUUID()), victim.level(), timeoutTicks);
    }

    public static boolean isRecentThreat(LivingEntity owner, Mob self, LivingEntity candidate) {
        int timeout = SummonConfig.GUARD_THREAT_MEMORY_SECONDS.get() * 20;
        return candidate == recentAttacker(owner, timeout)
                || candidate == recentAttacker(self, timeout)
                || candidate == recentAttack(owner, timeout);
    }

    public static void clear(UUID entityId) {
        ATTACKS.remove(entityId);
        HURTS.remove(entityId);
    }

    public static void clearAll() {
        ATTACKS.clear();
        HURTS.clear();
    }

    private static void pruneIfNeeded(ServerLevel level) {
        if (ATTACKS.size() < PRUNE_THRESHOLD && HURTS.size() < PRUNE_THRESHOLD) {
            return;
        }
        long now = level.getGameTime();
        ATTACKS.values().removeIf(attack -> attack.level() == level && now - attack.tick() > PRUNE_AGE_TICKS);
        HURTS.values().removeIf(attack -> attack.level() == level && now - attack.tick() > PRUNE_AGE_TICKS);
    }

    private static @Nullable LivingEntity resolve(@Nullable Attack attack, Level level, int timeoutTicks) {
        if (attack == null || !(level instanceof ServerLevel serverLevel) || attack.level() != serverLevel) {
            return null;
        }
        if (serverLevel.getGameTime() - attack.tick() > timeoutTicks) {
            return null;
        }
        Entity entity = serverLevel.getEntity(attack.targetId());
        return entity instanceof LivingEntity living && living.isAlive() ? living : null;
    }

    private SummonThreatMemory() {
    }
}
