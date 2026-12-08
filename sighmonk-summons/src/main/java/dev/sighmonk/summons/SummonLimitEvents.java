package dev.sighmonk.summons;

import io.redspace.ironsspellbooks.api.events.SpellSummonEvent;
import io.redspace.ironsspellbooks.capabilities.magic.SummonManager;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;

@EventBusSubscriber(modid = SighmonkSummons.MOD_ID)
public final class SummonLimitEvents {
    /** Summons refused while the spell was cast, cancelled when they try to join the level. */
    private static final Set<UUID> REFUSED = ConcurrentHashMap.newKeySet();

    @SubscribeEvent
    public static void onSpellSummon(SpellSummonEvent<?> event) {
        if (!SummonConfig.ENFORCE_MAX_SUMMONS.get()
                || !(event.getCaster() instanceof ServerPlayer player)
                || !(event.getCreature() instanceof Mob mob)
                || !SummonLimit.isIronSummon(mob)) {
            return;
        }
        if (!SummonLimit.allowNewSummon(player, mob.getUUID())) {
            REFUSED.add(mob.getUUID());
            SummonOrderService.invalidate(player);
        }
    }

    @SubscribeEvent
    public static void onEntityJoin(EntityJoinLevelEvent event) {
        if (event.getLevel().isClientSide()) {
            return;
        }
        boolean refused = REFUSED.remove(event.getEntity().getUUID());
        if (!refused) {
            if (event.loadedFromDisk()
                    || !SummonConfig.ENFORCE_MAX_SUMMONS.get()
                    || !(event.getEntity() instanceof Mob mob)
                    || !SummonLimit.isIronSummon(mob)
                    || !(SummonSources.ownerOf(mob) instanceof ServerPlayer player)
                    || SummonLimit.allowNewSummon(player, mob.getUUID())) {
                return;
            }
        }

        event.setCanceled(true);
        if (event.getEntity() instanceof Mob mob) {
            LivingEntity owner = SummonSources.ownerOf(mob);
            SummonManager.removeSummon(mob);
            mob.discard();
            if (owner instanceof ServerPlayer player) {
                SummonOrderService.invalidate(player);
            }
        }
    }

    private SummonLimitEvents() {
    }
}
