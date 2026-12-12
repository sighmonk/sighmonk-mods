package dev.sighmonk.spellsgear.gear.unlock;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;

/** Skill reward item grants of one player, persisted so a respec or a relog never duplicates a book. */
public final class ItemUnlockState {
    public static final ItemUnlockState EMPTY = new ItemUnlockState(List.of());

    private final List<ItemGrant> grants;

    public ItemUnlockState(List<ItemGrant> grants) {
        this.grants = List.copyOf(grants);
    }

    public List<ItemGrant> grants() {
        return grants;
    }

    /** Whether any reward still grants the item. */
    public boolean hasGrant(ResourceLocation item) {
        for (ItemGrant grant : grants) {
            if (grant.item().equals(item)) {
                return true;
            }
        }
        return false;
    }

    /** Adds or removes one reward's grant, keeping the state identical when nothing changed. */
    public ItemUnlockState withGrant(ResourceLocation item, String source, boolean granted) {
        boolean present = false;
        for (ItemGrant grant : grants) {
            if (grant.item().equals(item) && grant.source().equals(source)) {
                present = true;
                break;
            }
        }
        if (granted == present) {
            return this;
        }
        List<ItemGrant> next = new ArrayList<>(grants.size() + 1);
        for (ItemGrant grant : grants) {
            if (!(grant.item().equals(item) && grant.source().equals(source))) {
                next.add(grant);
            }
        }
        if (granted) {
            next.add(new ItemGrant(item, source));
        }
        return new ItemUnlockState(next);
    }

    /** Items the source granted that no other source still grants, so only those copies are removed. */
    public Set<ResourceLocation> itemsLostBy(String source) {
        Set<ResourceLocation> lost = new LinkedHashSet<>();
        for (ItemGrant grant : grants) {
            if (grant.source().equals(source)) {
                lost.add(grant.item());
            }
        }
        for (ItemGrant grant : grants) {
            if (!grant.source().equals(source)) {
                lost.remove(grant.item());
            }
        }
        return lost;
    }

    public ItemUnlockState withoutSource(String source) {
        List<ItemGrant> next = new ArrayList<>(grants.size());
        for (ItemGrant grant : grants) {
            if (!grant.source().equals(source)) {
                next.add(grant);
            }
        }
        return next.size() == grants.size() ? this : new ItemUnlockState(next);
    }

    public CompoundTag toTag() {
        ListTag list = new ListTag();
        for (ItemGrant grant : grants) {
            CompoundTag tag = new CompoundTag();
            tag.putString("item", grant.item().toString());
            tag.putString("source", grant.source());
            list.add(tag);
        }
        CompoundTag root = new CompoundTag();
        root.put("grants", list);
        return root;
    }

    public static ItemUnlockState fromTag(CompoundTag root) {
        ListTag list = root.getList("grants", Tag.TAG_COMPOUND);
        if (list.isEmpty()) {
            return EMPTY;
        }
        List<ItemGrant> parsed = new ArrayList<>(list.size());
        for (int i = 0; i < list.size(); i++) {
            CompoundTag tag = list.getCompound(i);
            ResourceLocation item = ResourceLocation.tryParse(tag.getString("item"));
            String source = tag.getString("source");
            if (item == null || source.isEmpty()) {
                continue;
            }
            parsed.add(new ItemGrant(item, source));
        }
        return parsed.isEmpty() ? EMPTY : new ItemUnlockState(parsed);
    }
}
