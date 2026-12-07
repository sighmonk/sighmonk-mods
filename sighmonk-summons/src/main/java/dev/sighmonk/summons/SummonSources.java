package dev.sighmonk.summons;

import io.redspace.ironsspellbooks.capabilities.magic.SummonManager;
import io.redspace.ironsspellbooks.entity.mobs.IMagicSummon;
import java.lang.reflect.Method;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.animal.Cat;
import net.minecraft.world.entity.animal.Parrot;
import net.minecraft.world.entity.animal.Wolf;
import org.jetbrains.annotations.Nullable;

/**
 * Resolves who owns a controllable mob without compile-time dependencies on optional mods.
 * Iron's summons use SummonManager, OwnableEntity covers vanilla TamableAnimal and Born in Chaos
 * minions, and Alshanex familiars are read through their getSummoner() method.
 */
public final class SummonSources {
    public static final String IRONS = "iron";
    public static final String PET = "pet";
    public static final String FAMILIAR = "familiar";
    public static final String BORN_IN_CHAOS = "born_in_chaos";

    private static final String FAMILIAR_NAMESPACE = "alshanex_familiars";
    private static final Map<Class<?>, Optional<Method>> SUMMONER_METHODS = new ConcurrentHashMap<>();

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
        return familiarOwner(mob);
    }

    /** Sitting tamed pets are left alone: no orders, no roster entry and no movement. */
    public static boolean isSitting(Mob mob) {
        return mob instanceof TamableAnimal tamable
                && (tamable.isInSittingPose() || tamable.isOrderedToSit());
    }

    public static boolean isControllable(Mob mob) {
        if (mob instanceof IMagicSummon) {
            return true;
        }
        boolean owned = mob instanceof OwnableEntity ownable && ownable.getOwner() instanceof LivingEntity;
        if (!owned) {
            owned = familiarOwner(mob) != null;
        }
        if (!owned) {
            return false;
        }
        return SummonConfig.CONTROL_ALL_OWNED_PETS.get() || matchesAllowlist(mob);
    }

    /**
     * Alshanex familiars expose their owner through {@code getSummoner()} instead of
     * {@link OwnableEntity}. The compat jars are runtime-only, so the method is resolved
     * reflectively and cached per entity class.
     */
    private static @Nullable LivingEntity familiarOwner(Mob mob) {
        ResourceLocation id = BuiltInRegistries.ENTITY_TYPE.getKey(mob.getType());
        if (id == null || !FAMILIAR_NAMESPACE.equals(id.getNamespace())) {
            return null;
        }
        Optional<Method> method = SUMMONER_METHODS.computeIfAbsent(mob.getClass(), SummonSources::findSummoner);
        if (method.isEmpty()) {
            return null;
        }
        try {
            return method.get().invoke(mob) instanceof LivingEntity living ? living : null;
        } catch (ReflectiveOperationException | RuntimeException ignored) {
            return null;
        }
    }

    private static Optional<Method> findSummoner(Class<?> type) {
        try {
            Method method = type.getMethod("getSummoner");
            return LivingEntity.class.isAssignableFrom(method.getReturnType())
                    ? Optional.of(method)
                    : Optional.empty();
        } catch (NoSuchMethodException exception) {
            return Optional.empty();
        }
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
        if (matchesId(id.toString().toLowerCase(Locale.ROOT), allowed)) {
            return true;
        }
        return matchesVanillaPetSupertype(mob, allowed);
    }

    private static boolean matchesId(String value, List<? extends String> allowed) {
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

    /** Modded wolves, cats and parrots extend the vanilla entity, so the vanilla id covers them. */
    private static boolean matchesVanillaPetSupertype(Mob mob, List<? extends String> allowed) {
        return (mob instanceof Wolf && containsIgnoreCase(allowed, "minecraft:wolf"))
                || (mob instanceof Cat && containsIgnoreCase(allowed, "minecraft:cat"))
                || (mob instanceof Parrot && containsIgnoreCase(allowed, "minecraft:parrot"));
    }

    private static boolean containsIgnoreCase(List<? extends String> allowed, String id) {
        for (String entry : allowed) {
            if (id.equalsIgnoreCase(entry)) {
                return true;
            }
        }
        return false;
    }

    private SummonSources() {
    }
}
