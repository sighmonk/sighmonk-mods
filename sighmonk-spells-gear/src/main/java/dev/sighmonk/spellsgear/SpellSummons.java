package dev.sighmonk.spellsgear;

import io.redspace.ironsspellbooks.api.util.RaycastBuilder;
import io.redspace.ironsspellbooks.capabilities.magic.SummonManager;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import org.jetbrains.annotations.Nullable;

/**
 * Summon lookup for the spells. Uses Iron's {@link SummonManager} directly so the module has no
 * dependency on sighmonk-summons.
 */
public final class SpellSummons {
    public static final double TARGET_RANGE = 24.0D;

    /** True for Iron's summons of any caster, so spells never retarget other people's pets. */
    public static boolean isSummon(Entity entity) {
        return SummonManager.getOwner(entity) != null;
    }

    /** Iron's summons and vanilla tamables, i.e. everything that fights for a player. */
    public static boolean isFriendly(Entity entity) {
        return isSummon(entity) || entity instanceof net.minecraft.world.entity.TamableAnimal;
    }

    public static List<Mob> owned(ServerPlayer player) {
        List<Mob> summons = new ArrayList<>();
        ServerLevel level = player.serverLevel();
        for (UUID id : SummonManager.getSummons(player)) {
            Entity entity = level.getEntity(id);
            if (entity instanceof Mob mob && mob.isAlive() && SummonManager.getOwner(mob) == player) {
                summons.add(mob);
            }
        }
        return summons;
    }

    /** The summon under the crosshair, otherwise the nearest owned summon. */
    public static @Nullable Mob findTarget(ServerPlayer player, @Nullable Mob exclude) {
        Mob lookedAt = crosshair(player);
        if (lookedAt != null && lookedAt != exclude) {
            return lookedAt;
        }
        Mob nearest = null;
        double nearestDistance = TARGET_RANGE * TARGET_RANGE;
        for (Mob mob : owned(player)) {
            if (mob == exclude) {
                continue;
            }
            double distance = player.distanceToSqr(mob);
            if (distance <= nearestDistance) {
                nearest = mob;
                nearestDistance = distance;
            }
        }
        return nearest;
    }

    /** Only the summon under the crosshair, no nearest fallback. */
    public static @Nullable Mob crosshair(ServerPlayer player) {
        return summonUnderCrosshair(player, true);
    }

    /**
     * The summon under the crosshair for the cosmetic indicator. Blocks are ignored so drawing the
     * indicator never forces chunk loads.
     */
    public static @Nullable Mob indicatorTarget(ServerPlayer player) {
        return summonUnderCrosshair(player, false);
    }

    private static @Nullable Mob summonUnderCrosshair(ServerPlayer player, boolean checkForBlocks) {
        if (SummonManager.getSummons(player).isEmpty()) {
            return null;
        }
        HitResult hit = RaycastBuilder.begin(player.level(), player)
                .range((float) TARGET_RANGE)
                .checkForBlocks(checkForBlocks)
                .filter(entity -> entity instanceof Mob mob
                        && mob.isAlive()
                        && SummonManager.getOwner(mob) == player)
                .build();
        if (hit instanceof EntityHitResult entityHit && entityHit.getEntity() instanceof Mob mob) {
            return mob;
        }
        return null;
    }

    private SpellSummons() {
    }
}
