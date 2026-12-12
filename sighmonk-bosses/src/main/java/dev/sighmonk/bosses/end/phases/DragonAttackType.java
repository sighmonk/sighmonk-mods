package dev.sighmonk.bosses.end.phases;

import java.util.Locale;
import org.jetbrains.annotations.Nullable;

/**
 * The attacks the reborn dragon can use, grouped by the class identity they belong to. The phase
 * tables in {@code dragon_phases.json} name one of these ids per attack.
 */
public enum DragonAttackType {
    DIVE(School.MELEE),
    WING_BUFFET(School.MELEE),
    PERCH(School.MELEE),
    FIREBALL_VOLLEY(School.RANGER),
    LINE_BREATH(School.RANGER),
    BREATH_CONE(School.DRAGON),
    HAZARD_ZONES(School.MAGE),
    BLINK(School.MAGE),
    DEBUFF_PULSE(School.MAGE),
    SUMMON_WAVE(School.SUMMONER),
    MINION_SHIELD(School.SUMMONER),
    MINION_DRAIN(School.SUMMONER);

    private final School school;

    DragonAttackType(School school) {
        this.school = school;
    }

    public School school() {
        return school;
    }

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    @Nullable
    public static DragonAttackType byId(String id) {
        for (DragonAttackType type : values()) {
            if (type.id().equals(id)) {
                return type;
            }
        }
        return null;
    }

    /** The four class identities the fight draws from, plus the dragon's own vanilla breath. */
    public enum School {
        MELEE,
        RANGER,
        MAGE,
        SUMMONER,
        DRAGON;

        @Nullable
        public static School byId(String id) {
            for (School school : values()) {
                if (school.name().equalsIgnoreCase(id)) {
                    return school;
                }
            }
            return null;
        }
    }
}
