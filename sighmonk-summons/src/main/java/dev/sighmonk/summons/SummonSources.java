package dev.sighmonk.summons;

import io.redspace.ironsspellbooks.capabilities.magic.SummonManager;
import io.redspace.ironsspellbooks.entity.mobs.IMagicSummon;
import java.util.List;
import java.util.Locale;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.OwnableEntity;
import org.jetbrains.annotations.Nullable;

/**
 * Resolves who owns a controllable mob without compile-time dependencies on optional mods.
 * Iron's summons use SummonManager, everything else implements OwnableEntity
 * (vanilla TamableAnimal, Born in Chaos controlled minions, Alshanex familiars).
 */
public final class SummonSources {
    public static final String IRONS = "iron";
    public static final String PET = "pet";
    public static final String FAMILIAR = "familiar";
    public static final String BORN_IN_CHAOS = "born_in_chaos";

    public static @Nullable LivingEntity ownerOf(Mob mob) {
        if (mob.level().isClientSide) {
            return null;
        }
        if (SummonManager.getOwner(mob) instanceof LivingEntity living) {
            return living;
        }
        if (mob instanceof OwnableEntity ownable && ownable.getOwner() instanceof LivingEntity living) {
            return living;
        }
        return null;
    }

    public static boolean isControllable(Mob mob) {
        if (mob instanceof IMagicSummon) {
            return true;
        }
        if (!(mob instanceof OwnableEntity ownable) || !(ownable.getOwner() instanceof LivingEntity)) {
            return false;
        }
        return SummonConfig.CONTROL_ALL_OWNED_PETS.get() || matchesAllowlist(mob);
    }

    public static String sourceLabel(Mob mob) {
        if (mob instanceof IMagicSummon) {
            return IRONS;
        }
        ResourceLocation id = BuiltInRegistries.ENTITY_TYPE.getKey(mob.getType());
        String namespace = id == null ? "" : id.getNamespace();
        return switch (namespace) {
            case "alshanex_familiars" -> FAMILIAR;
            case "born_in_chaos_v1" -> BORN_IN_CHAOS;
            default -> PET;
        };
    }

    public static boolean matchesAllowlist(Mob mob) {
        List<? extends String> allowed = SummonConfig.CONTROLLABLE_PETS.get();
        if (allowed.isEmpty()) {
            return false;
        }
        ResourceLocation id = BuiltInRegistries.ENTITY_TYPE.getKey(mob.getType());
        if (id == null) {
            return false;
        }
        String value = id.toString().toLowerCase(Locale.ROOT);
        for (String entry : allowed) {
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

    private SummonSources() {
    }
}
