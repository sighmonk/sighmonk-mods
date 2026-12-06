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
 * Sol Visage's Sunstrike is a short-lived Entity without AI or an owner field, so it cannot take
 * orders. The damage source still carries the caster, which is enough to stop it from hurting the
 * caster's own summons.
 */
@EventBusSubscriber(modid = SighmonkSummons.MOD_ID)
public final class SummonFriendlyFireEvents {
    private static final ResourceLocation SUNSTRIKE = ResourceLocation.fromNamespaceAndPath(
            "mowziesmobs", "sunstrike");

    @SubscribeEvent
    public static void onHurt(LivingIncomingDamageEvent event) {
        if (event.getEntity().level().isClientSide() || SummonConfig.SUNSTRIKE_FRIENDLY_FIRE.get()) {
            return;
        }
        DamageSource source = event.getSource();
        Entity direct = source.getDirectEntity();
        if (direct == null || !SUNSTRIKE.equals(BuiltInRegistries.ENTITY_TYPE.getKey(direct.getType()))) {
            return;
        }
        if (!(source.getEntity() instanceof ServerPlayer caster)) {
            return;
        }
        LivingEntity victim = event.getEntity();
        if (victim instanceof Mob mob && SummonSources.ownerOf(mob) == caster) {
            event.setCanceled(true);
        }
    }

    private SummonFriendlyFireEvents() {
    }
}
