package dev.sighmonk.summons;

import io.redspace.ironsspellbooks.capabilities.magic.SummonManager;
import net.minecraft.core.BlockPos;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.warden.Warden;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.living.LivingChangeTargetEvent;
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
        }
    }

    @SubscribeEvent
    public static void onTargetChange(LivingChangeTargetEvent event) {
        if (!(event.getEntity() instanceof Mob mob) || !SummonOrderData.hasStoredOrder(mob)) {
            return;
        }
        SummonOrderData data = SummonOrderData.read(mob);
        LivingEntity proposed = event.getNewAboutToBeSetTarget();

        switch (data.order()) {
            case ATTACK -> {
                LivingEntity desired = SummonOrderService.resolveTarget(mob, data.target());
                if (desired == null) {
                    SummonGoals.abandonAttack(mob, data);
                    event.setCanceled(true);
                } else if (proposed != desired) {
                    event.setNewAboutToBeSetTarget(desired);
                }
            }
            case PASSIVE -> {
                if (proposed == null) {
                    return;
                }
                LivingEntity owner = SummonGoals.owner(mob);
                LivingEntity attacker = owner != null ? owner.getLastHurtByMob() : null;
                if (proposed != attacker) {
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
                LivingEntity owner = SummonGoals.owner(mob);
                if (proposed != null && owner != null) {
                    double engage = SummonConfig.GUARD_ENGAGE_RADIUS.get();
                    if (proposed.distanceToSqr(owner) > engage * engage) {
                        event.setCanceled(true);
                    }
                }
            }
            case GOTO -> {
                if (proposed != null) {
                    event.setCanceled(true);
                }
            }
            default -> {
            }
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
