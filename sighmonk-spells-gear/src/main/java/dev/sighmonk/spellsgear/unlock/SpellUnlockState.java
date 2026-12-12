package dev.sighmonk.spellsgear.unlock;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;

/** Skill reward grants of one player, persisted so a respec or a relog never leaves a spell behind. */
public final class SpellUnlockState {
    public static final SpellUnlockState EMPTY = new SpellUnlockState(List.of());

    private final List<SpellGrant> grants;

    public SpellUnlockState(List<SpellGrant> grants) {
        this.grants = List.copyOf(grants);
    }

    public List<SpellGrant> grants() {
        return grants;
    }

    /** Whether any reward still grants the spell. */
    public boolean hasGrant(ResourceLocation spell) {
        for (SpellGrant grant : grants) {
            if (grant.spell().equals(spell)) {
                return true;
            }
        }
        return false;
    }

    public Set<ResourceLocation> spells() {
        Set<ResourceLocation> spells = new LinkedHashSet<>();
        for (SpellGrant grant : grants) {
            spells.add(grant.spell());
        }
        return spells;
    }

    /** Adds or removes one reward's grant, keeping the state identical when nothing changed. */
    public SpellUnlockState withGrant(ResourceLocation spell, String source, boolean granted) {
        boolean present = false;
        for (SpellGrant grant : grants) {
            if (grant.spell().equals(spell) && grant.source().equals(source)) {
                present = true;
                break;
            }
        }
        if (granted == present) {
            return this;
        }
        List<SpellGrant> next = new ArrayList<>(grants.size() + 1);
        for (SpellGrant grant : grants) {
            if (!(grant.spell().equals(spell) && grant.source().equals(source))) {
                next.add(grant);
            }
        }
        if (granted) {
            next.add(new SpellGrant(spell, source));
        }
        return new SpellUnlockState(next);
    }

    public SpellUnlockState withoutSource(String source) {
        List<SpellGrant> next = new ArrayList<>(grants.size());
        for (SpellGrant grant : grants) {
            if (!grant.source().equals(source)) {
                next.add(grant);
            }
        }
        return next.size() == grants.size() ? this : new SpellUnlockState(next);
    }

    public CompoundTag toTag() {
        ListTag list = new ListTag();
        for (SpellGrant grant : grants) {
            CompoundTag tag = new CompoundTag();
            tag.putString("spell", grant.spell().toString());
            tag.putString("source", grant.source());
            list.add(tag);
        }
        CompoundTag root = new CompoundTag();
        root.put("grants", list);
        return root;
    }

    public static SpellUnlockState fromTag(CompoundTag root) {
        ListTag list = root.getList("grants", Tag.TAG_COMPOUND);
        if (list.isEmpty()) {
            return EMPTY;
        }
        List<SpellGrant> parsed = new ArrayList<>(list.size());
        for (int i = 0; i < list.size(); i++) {
            CompoundTag tag = list.getCompound(i);
            ResourceLocation spell = ResourceLocation.tryParse(tag.getString("spell"));
            String source = tag.getString("source");
            if (spell == null || source.isEmpty()) {
                continue;
            }
            parsed.add(new SpellGrant(spell, source));
        }
        return parsed.isEmpty() ? EMPTY : new SpellUnlockState(parsed);
    }
}
