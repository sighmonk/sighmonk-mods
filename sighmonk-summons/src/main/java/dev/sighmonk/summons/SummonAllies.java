package dev.sighmonk.summons;

import io.redspace.ironsspellbooks.capabilities.magic.SummonManager;
import java.util.List;
import java.util.Locale;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.player.Player;
import org.jetbrains.annotations.Nullable;

public final class SummonAllies {
    public static boolean isAlly(@Nullable Entity candidate, @Nullable LivingEntity owner) {
        if (candidate == null || owner == null) {
            return false;
        }
        if (candidate == owner) {
            return true;
        }
        if (candidate.isAlliedTo(owner)) {
            return true;
        }
        if (SummonManager.getOwner(candidate) == owner) {
            return true;
        }
        return candidate instanceof OwnableEntity ownable && ownable.getOwner() == owner;
    }

    public static boolean isValidTarget(@Nullable Entity candidate, Mob self, LivingEntity owner,
            double maxDistanceSqr) {
        if (candidate == self || !(candidate instanceof LivingEntity living) || !living.isAlive()) {
            return false;
        }
        if (living == owner || isAlly(living, owner)) {
            return false;
        }
        if (living instanceof Player player) {
            if (!SummonPlayerSettings.pvp(owner)
                    || player.isCreative()
                    || player.isSpectator()
                    || player.isDeadOrDying()) {
                return false;
            }
        } else if (living instanceof Mob mob) {
            if (!SummonPlayerSettings.attackPassiveMobs(owner) && !(mob instanceof Enemy)) {
                return false;
            }
        } else {
            return false;
        }
        if (living.distanceToSqr(owner) > maxDistanceSqr) {
            return false;
        }
        return !isExcluded(living);
    }

    public static boolean isExcluded(Entity entity) {
        List<? extends String> excluded = SummonConfig.AGGRESSIVE_EXCLUDED_ENTITIES.get();
        if (excluded.isEmpty()) {
            return false;
        }
        ResourceLocation id = BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType());
        if (id == null) {
            return false;
        }
        String value = id.toString().toLowerCase(Locale.ROOT);
        for (String entry : excluded) {
            String pattern = entry.toLowerCase(Locale.ROOT);
            if (pattern.endsWith(":*")) {
                if (value.startsWith(pattern.substring(0, pattern.length() - 1))) {
                    return true;
                }
            } else if (value.equals(pattern)) {
                return true;
            }
        }
        return false;
    }

    private SummonAllies() {
    }
}
