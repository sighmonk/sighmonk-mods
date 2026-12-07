package dev.sighmonk.spells;

import net.neoforged.neoforge.common.ModConfigSpec;

/** Common config for the spells module. */
public final class SighmonkSpellsConfig {
    private static final ModConfigSpec.Builder BUILDER = new ModConfigSpec.Builder();

    public static final ModConfigSpec.IntValue ALL_FOR_ONE_ABSORBED_PER_LEVEL = BUILDER
            .comment("Summons All for One may absorb per spell level. The total is capped by max_absorbed.")
            .defineInRange("all_for_one.absorbed_per_level", 3, 1, 64);

    public static final ModConfigSpec.IntValue ALL_FOR_ONE_MAX_ABSORBED = BUILDER
            .comment("Hard cap on how many summons All for One can absorb in one cast.")
            .defineInRange("all_for_one.max_absorbed", 10, 1, 64);

    public static final ModConfigSpec SPEC = BUILDER.build();

    /** Absorbed summons allowed for a cast at the given spell level. */
    public static int absorbedLimit(int spellLevel) {
        int perLevel = ALL_FOR_ONE_ABSORBED_PER_LEVEL.get();
        int max = ALL_FOR_ONE_MAX_ABSORBED.get();
        return Math.max(1, Math.min(max, perLevel * Math.max(1, spellLevel)));
    }

    private SighmonkSpellsConfig() {
    }
}
