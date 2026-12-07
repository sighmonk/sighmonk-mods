package dev.sighmonk.summons;

import java.util.List;
import java.util.Locale;
import net.minecraft.resources.ResourceLocation;

/** Groups summon sounds for the client-side volume slider. */
public final class SummonSoundFilter {
    public enum Category {
        IDLE,
        STEPS,
        ATTACK,
        HURT,
        OTHER
    }

    private static final List<String> IDLE = List.of(
            "*.ambient", "*_ambient", "*idle*", "*.pant", "*.whine", "*.purr");
    private static final List<String> STEPS = List.of("entity.*.step", "*footstep*");
    private static final List<String> ATTACK = List.of("*attack*", "*charge*", "*shoot*", "*melee*");
    private static final List<String> HURT = List.of("*hurt*", "*damage*", "*death*", "*.die");

    public static Category categoryOf(ResourceLocation location) {
        String id = location.toString().toLowerCase(Locale.ROOT);
        if (matchesAny(id, IDLE)) {
            return Category.IDLE;
        }
        if (matchesAny(id, STEPS)) {
            return Category.STEPS;
        }
        if (matchesAny(id, ATTACK)) {
            return Category.ATTACK;
        }
        if (matchesAny(id, HURT)) {
            return Category.HURT;
        }
        return Category.OTHER;
    }

    public static boolean scales(Category category) {
        if (!SummonClientConfig.SPEC.isLoaded()) {
            return false;
        }
        return switch (category) {
            case IDLE -> SummonClientConfig.VOLUME_IDLE.get();
            case STEPS -> SummonClientConfig.VOLUME_STEPS.get();
            case ATTACK -> SummonClientConfig.VOLUME_ATTACK.get();
            case HURT -> SummonClientConfig.VOLUME_HURT.get();
            case OTHER -> SummonClientConfig.VOLUME_OTHER.get();
        };
    }

    public static float volume() {
        return SummonClientConfig.SPEC.isLoaded()
                ? SummonClientConfig.SUMMON_VOLUME.get().floatValue()
                : 0.0F;
    }

    private static boolean matchesAny(String value, List<String> patterns) {
        for (String pattern : patterns) {
            if (glob(pattern, value)) {
                return true;
            }
        }
        return false;
    }

    private static boolean glob(String pattern, String value) {
        if (!pattern.contains("*")) {
            return value.equals(pattern);
        }
        int index = 0;
        for (String part : pattern.split("\\*", -1)) {
            if (part.isEmpty()) {
                continue;
            }
            int found = value.indexOf(part, index);
            if (found < 0) {
                return false;
            }
            index = found + part.length();
        }
        return true;
    }

    private SummonSoundFilter() {
    }
}
