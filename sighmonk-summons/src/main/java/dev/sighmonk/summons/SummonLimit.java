package dev.sighmonk.summons;

import io.redspace.ironsspellbooks.capabilities.magic.SummonManager;
import io.redspace.ironsspellbooks.entity.mobs.IMagicSummon;
import java.util.UUID;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import org.jetbrains.annotations.Nullable;

public final class SummonLimit {
    public static int maxFor(ServerPlayer player) {
        AttributeInstance instance = player.getAttribute(ModAttributes.MAX_SUMMONS);
        double value = instance == null
                ? ModAttributes.MAX_SUMMONS.value().getDefaultValue()
                : instance.getValue();
        return Mth.clamp((int) Math.round(value), 0, 32);
    }

    public static int activeFor(ServerPlayer player) {
        return activeFor(player, null);
    }

    /** Counts only Iron's summons owned by the player; pets and compat summons never count. */
    public static int activeFor(ServerPlayer player, @Nullable UUID joining) {
        int count = 0;
        for (UUID id : SummonManager.getSummons(player)) {
            if (id.equals(joining)) {
                continue;
            }
            Entity entity = findEntity(player, id);
            if (entity instanceof Mob mob && mob.isAlive() && !mob.isRemoved()
                    && SummonSources.IRONS.equals(SummonSources.sourceLabel(mob))) {
                count++;
            }
        }
        return count;
    }

    private static @Nullable Entity findEntity(ServerPlayer player, UUID id) {
        Entity entity = player.serverLevel().getEntity(id);
        if (entity != null || player.getServer() == null) {
            return entity;
        }
        for (net.minecraft.server.level.ServerLevel level : player.getServer().getAllLevels()) {
            entity = level.getEntity(id);
            if (entity != null) {
                return entity;
            }
        }
        return null;
    }

    public static boolean isIronSummon(Mob mob) {
        return mob instanceof IMagicSummon
                && SummonSources.IRONS.equals(SummonSources.sourceLabel(mob));
    }

    /**
     * New summons are refused once the cap is reached. Existing summons above the cap stay put;
     * this only gates an entity that is about to join the level.
     */
    public static boolean allowNewSummon(ServerPlayer player, @Nullable UUID joining) {
        if (!SummonConfig.ENFORCE_MAX_SUMMONS.get()) {
            return true;
        }
        int active = activeFor(player, joining);
        int max = maxFor(player);
        if (active < max) {
            return true;
        }
        if (player.connection != null) {
            player.displayClientMessage(refusalMessage(active, max), true);
        }
        return false;
    }

    public static Component refusalMessage(int active, int max) {
        return Component.translatable("message.sighmonk_summons.max_summons", active, max);
    }

    private SummonLimit() {
    }
}
