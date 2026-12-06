package dev.sighmonk.summons;

import io.redspace.ironsspellbooks.capabilities.magic.SummonManager;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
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
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public final class SummonOrderService {
    private static final String RECALL_READY = "sighmonk_summons_recall_ready";

    public record RecallResult(int recalled, long cooldownTicksRemaining) {
    }

    public static List<Mob> ownedSummons(LivingEntity player) {
        if (!(player.level() instanceof ServerLevel level)) {
            return List.of();
        }
        List<Mob> summons = new ArrayList<>();
        for (UUID id : SummonManager.getSummons(player)) {
            Entity entity = level.getEntity(id);
            if (entity instanceof Mob mob && SummonGoals.isSummon(mob)) {
                summons.add(mob);
            }
        }
        return summons;
    }

    public static int apply(List<Mob> summons, Function<Mob, SummonOrderData> factory) {
        int applied = 0;
        for (Mob mob : summons) {
            SummonOrderData data = factory.apply(mob);
            data.write(mob);
            SummonGoals.ensure(mob);
            if (data.order() == SummonOrder.ATTACK) {
                LivingEntity target = resolveTarget(mob, data.target());
                if (target != null) {
                    mob.setTarget(target);
                }
            } else {
                mob.setTarget(null);
            }
            applied++;
        }
        return applied;
    }

    public static @Nullable LivingEntity resolveTarget(Entity context, @Nullable UUID uuid) {
        if (uuid == null || !(context.level() instanceof ServerLevel level)) {
            return null;
        }
        Entity entity = level.getEntity(uuid);
        return entity instanceof LivingEntity living && living.isAlive() ? living : null;
    }

    public static @Nullable LivingEntity pickCommandTarget(ServerPlayer player, double reach) {
        HitResult hit = player.pick(reach, 0.0F, true);
        if (hit instanceof EntityHitResult entityHit && entityHit.getEntity() instanceof LivingEntity living) {
            return living;
        }
        LivingEntity lastHurt = player.getLastHurtMob();
        if (isReachable(player, lastHurt, reach)) {
            return lastHurt;
        }
        LivingEntity attacker = player.getLastHurtByMob();
        return isReachable(player, attacker, reach) ? attacker : null;
    }

    private static boolean isReachable(ServerPlayer player, @Nullable LivingEntity target, double reach) {
        return target != null && target.isAlive() && player.distanceToSqr(target) <= reach * reach;
    }

    public static boolean isOwnedBy(Entity candidate, ServerPlayer player) {
        return SummonManager.getOwner(candidate) == player;
    }

    public static Vec3 guardSlot(Mob mob, LivingEntity owner, double radius, List<Mob> summons) {
        List<UUID> sorted = summons.stream().map(Entity::getUUID).sorted().toList();
        int index = sorted.indexOf(mob.getUUID());
        if (index < 0) {
            index = 0;
        }
        int count = Math.max(1, sorted.size());
        double angle = (Math.PI * 2.0D * index) / count;
        return new Vec3(
                owner.getX() + Math.cos(angle) * radius,
                owner.getY(),
                owner.getZ() + Math.sin(angle) * radius);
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
            if (data.order() == SummonOrder.STAY || data.order() == SummonOrder.GOTO) {
                SummonOrderData.order(SummonOrder.STAY, BlockPos.containing(x, player.getY(), z), 0.0D).write(mob);
            }
        }
        ServerLevel level = player.serverLevel();
        level.sendParticles(ParticleTypes.PORTAL, player.getX(), player.getY() + 1.0D, player.getZ(),
                40, 1.0D, 1.0D, 1.0D, 0.1D);
        level.playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 0.8F, 1.0F);
        persistent.putLong(RECALL_READY, now + SummonConfig.RECALL_COOLDOWN_SECONDS.get() * 20L);
        return new RecallResult(count, 0);
    }

    private SummonOrderService() {
    }
}
