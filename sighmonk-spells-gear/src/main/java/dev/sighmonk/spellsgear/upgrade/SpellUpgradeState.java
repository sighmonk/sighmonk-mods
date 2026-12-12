package dev.sighmonk.spellsgear.upgrade;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;

/**
 * Immutable spell modifiers of one player, persisted on the player and synced to its client so
 * tooltips show the numbers the server will actually use.
 */
public final class SpellUpgradeState {
    public static final SpellUpgradeState EMPTY = new SpellUpgradeState(List.of());

    private final List<SpellModifier> modifiers;
    private final Map<ResourceLocation, Map<SpellStat, List<SpellModifier>>> index;

    public SpellUpgradeState(List<SpellModifier> modifiers) {
        this.modifiers = List.copyOf(modifiers);
        this.index = index(this.modifiers);
    }

    public List<SpellModifier> modifiers() {
        return modifiers;
    }

    public double apply(ResourceLocation spell, SpellStat stat, double base) {
        Map<SpellStat, List<SpellModifier>> byStat = index.get(spell);
        if (byStat == null) {
            return base;
        }
        List<SpellModifier> matching = byStat.get(stat);
        if (matching == null) {
            return base;
        }
        return stat.apply(base, matching);
    }

    /**
     * Replaces whatever the given reward previously contributed to this spell and stat. A null
     * {@code replacement} simply removes the reward's entry, which is how a lock cleans up.
     */
    public SpellUpgradeState withModifier(ResourceLocation spell, SpellStat stat, String source,
            SpellModifier replacement) {
        List<SpellModifier> next = new ArrayList<>(modifiers.size() + 1);
        for (SpellModifier modifier : modifiers) {
            boolean sameSlot = modifier.spell().equals(spell)
                    && modifier.stat() == stat
                    && modifier.source().equals(source);
            if (!sameSlot) {
                next.add(modifier);
            }
        }
        if (replacement != null) {
            next.add(replacement);
        }
        return new SpellUpgradeState(next);
    }

    public SpellUpgradeState withoutSource(String source) {
        List<SpellModifier> next = new ArrayList<>(modifiers.size());
        for (SpellModifier modifier : modifiers) {
            if (!modifier.source().equals(source)) {
                next.add(modifier);
            }
        }
        return next.size() == modifiers.size() ? this : new SpellUpgradeState(next);
    }

    public CompoundTag toTag() {
        ListTag list = new ListTag();
        for (SpellModifier modifier : modifiers) {
            CompoundTag tag = new CompoundTag();
            tag.putString("spell", modifier.spell().toString());
            tag.putString("stat", modifier.stat().id());
            tag.putString("source", modifier.source());
            tag.putString("operation", modifier.operation().id());
            tag.putDouble("value", modifier.value());
            list.add(tag);
        }
        CompoundTag root = new CompoundTag();
        root.put("modifiers", list);
        return root;
    }

    public static SpellUpgradeState fromTag(CompoundTag root) {
        ListTag list = root.getList("modifiers", Tag.TAG_COMPOUND);
        if (list.isEmpty()) {
            return EMPTY;
        }
        List<SpellModifier> parsed = new ArrayList<>(list.size());
        for (int i = 0; i < list.size(); i++) {
            CompoundTag tag = list.getCompound(i);
            ResourceLocation spell = ResourceLocation.tryParse(tag.getString("spell"));
            SpellStat stat = SpellStat.byId(tag.getString("stat")).orElse(null);
            SpellModifierOperation operation = SpellModifierOperation.byId(tag.getString("operation")).orElse(null);
            if (spell == null || stat == null || operation == null) {
                continue;
            }
            parsed.add(new SpellModifier(spell, stat, tag.getString("source"), operation, tag.getDouble("value")));
        }
        return parsed.isEmpty() ? EMPTY : new SpellUpgradeState(parsed);
    }

    private static Map<ResourceLocation, Map<SpellStat, List<SpellModifier>>> index(List<SpellModifier> modifiers) {
        if (modifiers.isEmpty()) {
            return Map.of();
        }
        Map<ResourceLocation, Map<SpellStat, List<SpellModifier>>> bySpell = new HashMap<>();
        for (SpellModifier modifier : modifiers) {
            bySpell.computeIfAbsent(modifier.spell(), key -> new EnumMap<>(SpellStat.class))
                    .computeIfAbsent(modifier.stat(), key -> new ArrayList<>())
                    .add(modifier);
        }
        Map<ResourceLocation, Map<SpellStat, List<SpellModifier>>> result = new HashMap<>();
        bySpell.forEach((spell, byStat) -> {
            Map<SpellStat, List<SpellModifier>> frozen = new EnumMap<>(SpellStat.class);
            byStat.forEach((stat, list) -> frozen.put(stat, List.copyOf(list)));
            result.put(spell, Collections.unmodifiableMap(frozen));
        });
        return Collections.unmodifiableMap(result);
    }
}
