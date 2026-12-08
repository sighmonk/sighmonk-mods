package dev.sighmonk.summons;

import io.redspace.ironsspellbooks.capabilities.magic.SummonManager;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public final class SummonOrderService {
    public static final String RECALL_READY = "sighmonk_summons_recall_ready";
    private static final int CACHE_TICKS = 10;
    private static final Map<UUID, CachedSummons> CACHE = new ConcurrentHashMap<>();

    private record CachedSummons(ServerLevel level, long tick, List<Mob> summons) {
    }

    public record RecallResult(int recalled, long cooldownTicksRemaining) {
    }

    public static List<Mob> ownedSummons(LivingEntity player) {
        if (!(player.level() instanceof ServerLevel level)) {
            return List.of();
        }
        long now = level.getGameTime();
        CachedSummons cached = CACHE.get(player.getUUID());
        if (cached != null && cached.level() == level && now - cached.tick() <= CACHE_TICKS) {
            return cached.summons();
        }
        List<Mob> summons = collectSummons(player, level);
        CACHE.put(player.getUUID(), new CachedSummons(level, now, summons));
        return summons;
    }

    private static List<Mob> collectSummons(LivingEntity player, ServerLevel level) {
        List<Mob> summons = new ArrayList<>();
        java.util.Set<UUID> seen = new java.util.HashSet<>();
        for (UUID id : SummonManager.getSummons(player)) {
            Entity entity = level.getEntity(id);
            if (entity instanceof Mob mob && SummonGoals.isControllable(mob)
                    && !SummonSources.isSitting(mob) && seen.add(mob.getUUID())) {
                summons.add(mob);
            }
        }
        double radius = SummonConfig.PET_SCAN_RADIUS.get();
        List<Mob> nearby = level.getEntitiesOfClass(Mob.class, player.getBoundingBox().inflate(radius),
                mob -> mob != player
                        && SummonSources.ownerOf(mob) == player
                        && SummonGoals.isControllable(mob)
                        && !SummonSources.isSitting(mob));
        for (Mob mob : nearby) {
            if (seen.add(mob.getUUID())) {
                summons.add(mob);
            }
        }
        return summons;
    }

    /** Owned summons shown in the roster, honouring the per-player pets-in-roster toggle. */
    public static List<Mob> rosterSummons(ServerPlayer player) {
        return filterRoster(ownedSummons(player), SummonPlayerSettings.includePetsInRoster(player));
    }

    static List<Mob> filterRoster(List<Mob> summons, boolean includePets) {
        if (includePets) {
            return summons;
        }
        return summons.stream()
                .filter(mob -> SummonSources.IRONS.equals(SummonSources.sourceLabel(mob)))
                .toList();
    }

    public static void invalidate(LivingEntity player) {
        CACHE.remove(player.getUUID());
    }

    public static int apply(List<Mob> summons, Function<Mob, SummonOrderData> factory) {
        int applied = 0;
        for (Mob mob : summons) {
            SummonOrderData data = factory.apply(mob);
            data.write(mob);
            SummonGoals.ensure(mob);
            SummonGlowService.refresh(mob);
            mob.setTarget(null);
            applied++;
        }
        return applied;
    }

    public static @Nullable LivingEntity nearestThreat(Mob self, Entity center, LivingEntity owner, double radius) {
        double radiusSqr = radius * radius;
        List<LivingEntity> candidates = center.level().getEntitiesOfClass(LivingEntity.class,
                new AABB(center.blockPosition()).inflate(radius),
                candidate -> SummonAllies.isValidTarget(candidate, self, owner, radiusSqr));
        return candidates.stream()
                .min(Comparator.comparingDouble(candidate -> candidate.distanceToSqr(center)))
                .orElse(null);
    }

    /**
     * Prefers the closest threat no sibling summon is already fighting, so a group of aggressive
     * summons spreads over a group of enemies instead of piling onto one. The owner leash is twice
     * {@code radius}, so a summon that chases an enemy does not snap back after a few blocks.
     */
    public static @Nullable LivingEntity pickAggressiveTarget(Mob self, LivingEntity owner, double radius) {
        double leashSqr = radius * radius * 4.0D;
        List<LivingEntity> candidates = self.level().getEntitiesOfClass(LivingEntity.class,
                new AABB(self.blockPosition()).inflate(radius),
                candidate -> SummonAllies.isValidTarget(candidate, self, owner, leashSqr));
        if (candidates.isEmpty()) {
            return null;
        }
        Set<UUID> claimed = claimedTargets(owner, self);
        LivingEntity nearest = null;
        double nearestDistance = Double.MAX_VALUE;
        LivingEntity nearestUnclaimed = null;
        double unclaimedDistance = Double.MAX_VALUE;
        for (LivingEntity candidate : candidates) {
            double distance = self.distanceToSqr(candidate);
            if (distance < nearestDistance) {
                nearest = candidate;
                nearestDistance = distance;
            }
            if (!claimed.contains(candidate.getUUID()) && distance < unclaimedDistance) {
                nearestUnclaimed = candidate;
                unclaimedDistance = distance;
            }
        }
        return nearestUnclaimed != null ? nearestUnclaimed : nearest;
    }

    /**
     * Returns a target to switch to, or null to keep the current one. Spreads a group that shares
     * one enemy and prefers a free enemy that is clearly closer; never jumps to a claimed target.
     */
    public static @Nullable LivingEntity retargetAggressive(Mob self, LivingEntity owner, double radius,
            @Nullable LivingEntity current) {
        LivingEntity preferred = pickAggressiveTarget(self, owner, radius);
        if (preferred == null || preferred == current) {
            return null;
        }
        Set<UUID> claimed = claimedTargets(owner, self);
        if (claimed.contains(preferred.getUUID())) {
            return null;
        }
        if (current != null && claimed.contains(current.getUUID())) {
            return preferred;
        }
        if (current != null && self.distanceToSqr(preferred) + 16.0D < self.distanceToSqr(current)) {
            return preferred;
        }
        return null;
    }

    /** Targets of the owner's other summons, keyed by UUID. */
    private static Set<UUID> claimedTargets(LivingEntity owner, Mob self) {
        Set<UUID> claimed = new HashSet<>();
        for (Mob sibling : ownedSummons(owner)) {
            LivingEntity target = sibling.getTarget();
            if (sibling != self && target != null && target.isAlive()) {
                claimed.add(target.getUUID());
            }
        }
        return claimed;
    }

    public static Vec3 guardSlot(Mob mob, LivingEntity owner, double radius, List<Mob> summons,
            @Nullable LivingEntity threat) {
        List<UUID> sorted = summons.stream().map(Entity::getUUID).sorted().toList();
        int index = sorted.indexOf(mob.getUUID());
        if (index < 0) {
            index = 0;
        }
        int count = Math.max(1, sorted.size());
        double angle;
        if (threat != null) {
            double base = Math.atan2(threat.getZ() - owner.getZ(), threat.getX() - owner.getX());
            double spread = Math.toRadians(120.0D);
            angle = count == 1 ? base : base + spread * (((double) index / (count - 1)) - 0.5D);
        } else {
            angle = -Math.PI * 0.5D + (Math.PI * 2.0D * index) / count;
        }
        double slotRadius = Math.max(1.5D, radius + (index % 3) * 0.35D);
        return new Vec3(
                owner.getX() + Math.cos(angle) * slotRadius,
                owner.getY(),
                owner.getZ() + Math.sin(angle) * slotRadius);
    }

    public static RecallResult recall(ServerPlayer player) {
        long now = player.level().getGameTime();
        CompoundTag persistent = player.getPersistentData();
        long readyAt = persistent.getLong(RECALL_READY);
        if (now < readyAt) {
            return new RecallResult(0, readyAt - now);
        }
        List<Mob> summons = ownedSummons(player);
        if (summons.isEmpty()) {
            return new RecallResult(0, 0);
        }
        int count = summons.size();
        for (int i = 0; i < count; i++) {
            Mob mob = summons.get(i);
            double angle = (Math.PI * 2.0D * i) / count;
            double x = player.getX() + Math.cos(angle) * 1.25D;
            double z = player.getZ() + Math.sin(angle) * 1.25D;
            mob.teleportTo(x, player.getY(), z);
            mob.getNavigation().stop();
            mob.setTarget(null);
            SummonOrderData data = SummonOrderData.read(mob);
            if (data.order() == SummonOrder.STAY) {
                SummonOrderData.order(SummonOrder.STAY, BlockPos.containing(x, player.getY(), z), 0.0D)
                        .write(mob);
            }
        }
        ServerLevel level = player.serverLevel();
        level.sendParticles(ParticleTypes.PORTAL, player.getX(), player.getY() + 1.0D, player.getZ(),
                40, 1.0D, 1.0D, 1.0D, 0.1D);
        level.playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 0.8F, 1.0F);
        persistent.putLong(RECALL_READY, now + SummonConfig.RECALL_COOLDOWN_SECONDS.get() * 20L);
        invalidate(player);
        return new RecallResult(count, 0);
    }

    public static String activeOrder(ServerPlayer player) {
        if (SummonSmartMode.isActive(player)) {
            return SummonSmartMode.ORDER_ID;
        }
        List<Mob> summons = ownedSummons(player);
        if (summons.isEmpty()) {
            return SummonOrder.FOLLOW.id();
        }
        Map<SummonOrder, Integer> counts = new EnumMap<>(SummonOrder.class);
        for (Mob mob : summons) {
            counts.merge(SummonOrderData.read(mob).order(), 1, Integer::sum);
        }
        return counts.entrySet().stream()
                .max(Map.Entry.comparingByValue())
                .map(entry -> entry.getKey().id())
                .orElse(SummonOrder.FOLLOW.id());
    }

    private SummonOrderService() {
    }
}
