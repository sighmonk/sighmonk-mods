package dev.sighmonk.spellsgear.upgrade;

import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * The spell values a skill node may modify. Every value is resolved per player and per spell, so
 * nothing here touches mobs, summons or other players.
 *
 * <ul>
 *   <li>{@code cooldown} - ticks; {@code addition} is authored in seconds, the result never drops
 *       below {@value #MIN_COOLDOWN_TICKS} ticks.</li>
 *   <li>{@code mana} - points; {@code addition} is authored in points, the result never drops below
 *       zero.</li>
 *   <li>{@code power} - Iron's power points; {@code addition} is authored in points, the result
 *       never drops below zero.</li>
 *   <li>{@code cast_time} - ticks; {@code addition} is authored in seconds, a non-instant cast
 *       never drops below one tick.</li>
 * </ul>
 *
 * <p>Stats that Iron's Spells only exposes as spell constants ({@code level}, {@code range},
 * {@code radius}, {@code duration}) are intentionally absent: the mod rejects them at config parse
 * time instead of applying them to the wrong hook.
 */
public enum SpellStat {
    COOLDOWN("cooldown", 20.0, 5.0),
    MANA("mana", 1.0, 0.0),
    POWER("power", 1.0, 0.0),
    CAST_TIME("cast_time", 20.0, 1.0);

    public static final int MIN_COOLDOWN_TICKS = 5;

    private final String id;
    private final double additionScale;
    private final double floor;

    SpellStat(String id, double additionScale, double floor) {
        this.id = id;
        this.additionScale = additionScale;
        this.floor = floor;
    }

    public String id() {
        return id;
    }

    /**
     * Adds every addition, then applies every multiplier. A zero base (no cooldown, no mana cost,
     * instant cast) is returned untouched; otherwise the result is clamped to this stat's floor.
     */
    public double apply(double base, List<SpellModifier> modifiers) {
        if (base <= 0) {
            return base;
        }
        double additions = 0;
        double multiplier = 1;
        for (SpellModifier modifier : modifiers) {
            switch (modifier.operation()) {
                case ADDITION -> additions += modifier.value() * additionScale;
                case MULTIPLY_TOTAL -> multiplier *= 1.0 + modifier.value();
            }
        }
        return Math.max(floor, (base + additions) * multiplier);
    }

    public static Optional<SpellStat> byId(String id) {
        for (SpellStat stat : values()) {
            if (stat.id.equals(id)) {
                return Optional.of(stat);
            }
        }
        return Optional.empty();
    }

    public static String ids() {
        return Arrays.stream(values()).map(SpellStat::id).collect(Collectors.joining(", "));
    }
}
