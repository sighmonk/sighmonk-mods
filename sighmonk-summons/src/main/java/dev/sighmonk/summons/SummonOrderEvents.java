package dev.sighmonk.summons;

import io.redspace.ironsspellbooks.api.events.SpellDamageEvent;
import io.redspace.ironsspellbooks.capabilities.magic.SummonManager;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.monster.warden.Warden;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.living.AnimalTameEvent;
import net.neoforged.neoforge.event.entity.living.LivingChangeTargetEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.MobEffectEvent;
import org.jetbrains.annotations.Nullable;

@EventBusSubscriber(modid = SighmonkSummons.MOD_ID)
public final class SummonOrderEvents {
    @SubscribeEvent
    public static void onEntityJoin(EntityJoinLevelEvent event) {
        if (event.getLevel().isClientSide()) {
            return;
        }
        if (event.getEntity() instanceof Mob mob) {
            SummonGoals.ensure(mob);
            if (SummonGoals.isControllable(mob)) {
                SummonGlowService.refresh(mob);
                if (SummonSources.ownerOf(mob) instanceof ServerPlayer owner
                        && SummonSmartMode.isActive(owner)
                        && (SummonPlayerSettings.includePetsInRoster(owner)
                                || SummonSources.IRONS.equals(SummonSources.sourceLabel(mob)))) {
                    SummonRosterMemory.restore(mob);
                }
            }
        }
    }

    @SubscribeEvent
    public static void onTame(AnimalTameEvent event) {
        if (!(event.getAnimal() instanceof Mob mob) || !(event.getTamer() instanceof ServerPlayer player)) {
            return;
        }
        SummonGoals.ensure(mob);
        SummonGlowService.refresh(mob);
        SummonOrderService.invalidate(player);
        SummonStateService.send(player);
    }

    @SubscribeEvent
    public static void onTargetChange(LivingChangeTargetEvent event) {
        if (!(event.getEntity() instanceof Mob mob) || !SummonOrderData.hasStoredOrder(mob)) {
            return;
        }
        SummonOrderData data = SummonOrderData.read(mob);
        LivingEntity proposed = event.getNewAboutToBeSetTarget();
        LivingEntity owner = SummonGoals.owner(mob);

        switch (data.order()) {
            case AGGRESSIVE -> {
                if (proposed != null && !isAllowedAggressiveTarget(mob, owner, proposed)) {
                    event.setCanceled(true);
                }
            }
            case STAY -> {
                BlockPos anchor = data.anchor();
                if (proposed != null && anchor != null) {
                    double leash = SummonConfig.STAY_LEASH_RADIUS.get();
                    if (proposed.distanceToSqr(Vec3.atCenterOf(anchor)) > leash * leash) {
                        event.setCanceled(true);
                    }
                }
            }
            case GUARD -> {
                if (proposed != null) {
                    if (owner == null) {
                        event.setCanceled(true);
                        return;
                    }
                    if (SummonConfig.GUARD_ONLY_RETALIATE.get()
                            && !SummonThreatMemory.isRecentThreat(owner, mob, proposed)) {
                        event.setCanceled(true);
                        return;
                    }
                    double engage = SummonConfig.GUARD_ENGAGE_RADIUS.get();
                    if (proposed.distanceToSqr(owner) > engage * engage
                            || SummonAllies.isAlly(proposed, owner)) {
                        event.setCanceled(true);
                    }
                }
            }
            case FOLLOW -> {
                if (proposed != null && owner != null) {
                    LivingEntity focus = FollowTargetGoal.focusFor(mob, owner);
                    if (focus != null && focus != proposed) {
                        event.setCanceled(true);
                    }
                }
            }
            default -> {
            }
        }
    }

    private static boolean isAllowedAggressiveTarget(Mob mob, @Nullable LivingEntity owner,
            LivingEntity proposed) {
        if (owner == null) {
            return false;
        }
        if (proposed instanceof Player player && (!SummonPlayerSettings.pvp(owner)
                || player.isCreative() || player.isSpectator())) {
            return false;
        }
        if (!SummonPlayerSettings.attackPassiveMobs(owner)
                && proposed instanceof Mob target
                && !(target instanceof Enemy)) {
            return false;
        }
        if (SummonAllies.isAlly(proposed, owner) || SummonAllies.isExcluded(proposed)) {
            return false;
        }
        double leash = SummonConfig.AGGRESSIVE_RADIUS.get() * 2.0D;
        return proposed.distanceToSqr(mob) <= leash * leash;
    }

    @SubscribeEvent
    public static void onLivingDamage(LivingDamageEvent.Post event) {
        if (event.getEntity().level().isClientSide()) {
            return;
        }
        Entity attacker = event.getSource().getEntity();
        if (attacker instanceof LivingEntity living && living != event.getEntity()) {
            SummonThreatMemory.recordAttack(living, event.getEntity());
            SummonThreatMemory.recordHurt(event.getEntity(), living);
        }
    }

    @SubscribeEvent
    public static void onSpellDamage(SpellDamageEvent event) {
        if (event.getEntity().level().isClientSide()) {
            return;
        }
        Entity attacker = event.getSpellDamageSource().getEntity();
        if (attacker instanceof LivingEntity living && living != event.getEntity()) {
            SummonThreatMemory.recordAttack(living, event.getEntity());
            SummonThreatMemory.recordHurt(event.getEntity(), living);
        }
    }

    @SubscribeEvent
    public static void onLivingDeath(LivingDeathEvent event) {
        if (event.getEntity() instanceof Mob mob) {
            SummonGlowService.clear(mob);
        }
    }

    @SubscribeEvent
    public static void onEffectApplicable(MobEffectEvent.Applicable event) {
        if (event.getEffectInstance().is(MobEffects.DARKNESS) && isSummonedWarden(event.getEffectSource())) {
            event.setResult(MobEffectEvent.Applicable.Result.DO_NOT_APPLY);
        }
    }

    @SubscribeEvent
    public static void onEffectAdded(MobEffectEvent.Added event) {
        if (event.getEffectInstance().is(MobEffects.DARKNESS) && isSummonedWarden(event.getEffectSource())) {
            event.getEntity().removeEffect(MobEffects.DARKNESS);
        }
    }

    private static boolean isSummonedWarden(@Nullable Entity source) {
        return source instanceof Warden && SummonManager.getOwner(source) != null;
    }

    private SummonOrderEvents() {
    }
}
