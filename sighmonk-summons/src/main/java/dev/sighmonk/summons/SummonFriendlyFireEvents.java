package dev.sighmonk.summons;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

/**
 * Stops a player's summons and pets from damaging their own group unless friendly fire is on.
 * Sol Visage's Sunstrike is a short-lived Entity without AI or an owner field, so its caster is
 * read from the damage source and treated as the group owner.
 */
@EventBusSubscriber(modid = SighmonkSummons.MOD_ID)
public final class SummonFriendlyFireEvents {
    private static final ResourceLocation SUNSTRIKE = ResourceLocation.fromNamespaceAndPath(
            "mowziesmobs", "sunstrike");

    @SubscribeEvent
    public static void onHurt(LivingIncomingDamageEvent event) {
        if (event.getEntity().level().isClientSide()) {
            return;
        }
        DamageSource source = event.getSource();
        LivingEntity owner = groupOwner(source);
        if (owner == null || SummonPlayerSettings.friendlyFire(owner)) {
            return;
        }
        LivingEntity victim = event.getEntity();
        if (victim == owner || SummonAllies.isAlly(victim, owner)) {
            event.setCanceled(true);
        }
    }

    private static LivingEntity groupOwner(DamageSource source) {
        Entity attacker = source.getEntity();
        if (attacker instanceof Mob mob) {
            return SummonSources.ownerOf(mob);
        }
        if (attacker instanceof ServerPlayer caster && isSunstrike(source.getDirectEntity())) {
            return caster;
        }
        return null;
    }

    private static boolean isSunstrike(Entity direct) {
        return direct != null
                && SUNSTRIKE.equals(BuiltInRegistries.ENTITY_TYPE.getKey(direct.getType()));
    }

    private SummonFriendlyFireEvents() {
    }
}
