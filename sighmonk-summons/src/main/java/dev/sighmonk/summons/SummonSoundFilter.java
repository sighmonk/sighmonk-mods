package dev.sighmonk.summons;

import java.util.Locale;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.Mob;

/** Decides which sounds are idle ambience of a mob the mod controls. */
public final class SummonSoundFilter {
    public static boolean enabled() {
        return SummonConfig.SPEC.isLoaded() && SummonConfig.MUTE_SUMMON_IDLE_SOUNDS.get();
    }

    public static boolean isIdle(SoundEvent sound) {
        return isIdle(sound.getLocation());
    }

    public static boolean isIdle(ResourceLocation location) {
        String id = location.toString().toLowerCase(Locale.ROOT);
        for (String pattern : SummonConfig.MUTED_SUMMON_SOUND_PATTERNS.get()) {
            if (glob(pattern.toLowerCase(Locale.ROOT), id)) {
                return true;
            }
        }
        return false;
    }

    public static boolean isOwned(Mob mob) {
        if (mob.level().isClientSide) {
            return SummonClientHooks.isOwnedSummon(mob.getUUID());
        }
        return SummonSources.ownerOf(mob) != null;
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
