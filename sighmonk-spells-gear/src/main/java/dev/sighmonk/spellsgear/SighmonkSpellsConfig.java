package dev.sighmonk.spellsgear;

import java.util.List;
import net.minecraft.resources.ResourceLocation;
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

    public static final ModConfigSpec.ConfigValue<List<? extends String>> GATED_SPELLS = BUILDER
            .comment("Spells every player must learn before casting or crafting, wherever the scroll or",
                    "spellbook came from. Pufferfish Skills grants them with the sighmonk:spell_unlock reward.",
                    "Loot is not filtered: a scroll of a locked spell still drops, but stays inert until unlocked.")
            .defineListAllowEmpty("gated_spells", List.of(), () -> "irons_spellbooks:fireball",
                    value -> value instanceof String string && ResourceLocation.tryParse(string) != null);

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
