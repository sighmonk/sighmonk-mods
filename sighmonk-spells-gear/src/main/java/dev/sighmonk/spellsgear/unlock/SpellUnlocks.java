package dev.sighmonk.spellsgear.unlock;

import dev.sighmonk.spellsgear.SighmonkSpellsGear;
import dev.sighmonk.spellsgear.SighmonkSpellsConfig;
import dev.sighmonk.spellsgear.mixin.SyncedSpellDataAccessor;
import io.redspace.ironsspellbooks.api.magic.LearnedSpellData;
import io.redspace.ironsspellbooks.api.magic.MagicData;
import io.redspace.ironsspellbooks.api.registry.SpellRegistry;
import io.redspace.ironsspellbooks.api.spells.AbstractSpell;
import io.redspace.ironsspellbooks.capabilities.magic.SyncedSpellData;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.attachment.IAttachmentHolder;
import net.neoforged.neoforge.attachment.IAttachmentSerializer;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

/**
 * Per-player gated spell unlocks. A spell listed in {@code gated_spells} only becomes castable and
 * craftable once a Pufferfish Skills reward learned it, using Iron's Spells' own learned-spell set.
 */
public final class SpellUnlocks {
    private static final DeferredRegister<AttachmentType<?>> ATTACHMENT_TYPES =
            DeferredRegister.create(NeoForgeRegistries.Keys.ATTACHMENT_TYPES, SighmonkSpellsGear.MOD_ID);

    public static final DeferredHolder<AttachmentType<?>, AttachmentType<SpellUnlockState>> STATE =
            ATTACHMENT_TYPES.register("spell_unlocks",
                    () -> AttachmentType.builder(() -> SpellUnlockState.EMPTY)
                            .serialize(new Serializer())
                            .copyOnDeath()
                            .build());

    private static List<? extends String> cachedRaw = List.of();
    private static Set<ResourceLocation> cachedIds = Set.of();

    public static void register(IEventBus modEventBus) {
        ATTACHMENT_TYPES.register(modEventBus);
    }

    /** Whether the spell must be learned before it can be used or crafted. */
    public static boolean isGated(ResourceLocation spell) {
        if (!SighmonkSpellsConfig.SPEC.isLoaded()) {
            return false;
        }
        List<? extends String> raw = SighmonkSpellsConfig.GATED_SPELLS.get();
        if (!raw.equals(cachedRaw)) {
            cachedIds = parse(raw);
            cachedRaw = List.copyOf(raw);
        }
        return cachedIds.contains(spell);
    }

    public static SpellUnlockState get(Player player) {
        return player.getData(STATE.get());
    }

    /**
     * Applies one reward's grant. {@code count} is the number of unlocked ranks, so zero means the
     * node is locked. The spell is learned on the first grant and forgotten once no reward grants
     * it any more, which keeps a respec from leaving a usable spell behind.
     */
    public static void apply(Player player, String source, AbstractSpell spell, int count) {
        SpellUnlockState current = get(player);
        SpellUnlockState next = current.withGrant(spell.getSpellResource(), source, count > 0);
        if (next == current) {
            return;
        }
        player.setData(STATE.get(), next);
        boolean before = current.hasGrant(spell.getSpellResource());
        boolean after = next.hasGrant(spell.getSpellResource());
        if (after && !before) {
            learn(player, spell);
        } else if (before && !after) {
            forget(player, spell.getSpellResource());
        }
    }

    public static void removeSource(Player player, String source) {
        SpellUnlockState current = get(player);
        SpellUnlockState next = current.withoutSource(source);
        if (next == current) {
            return;
        }
        player.setData(STATE.get(), next);
        Set<ResourceLocation> remaining = next.spells();
        for (ResourceLocation spell : current.spells()) {
            if (!remaining.contains(spell)) {
                forget(player, spell);
            }
        }
    }

    /** Forgets every spell this mod granted, then clears the state so rewards can rebuild it. */
    public static void revokeTracked(Player player) {
        SpellUnlockState current = get(player);
        if (current.grants().isEmpty()) {
            return;
        }
        player.setData(STATE.get(), SpellUnlockState.EMPTY);
        for (ResourceLocation spell : current.spells()) {
            forget(player, spell);
        }
    }

    public static void learn(Player player, AbstractSpell spell) {
        SyncedSpellData synced = MagicData.getPlayerMagicData(player).getSyncedData();
        LearnedSpellData learned = ((SyncedSpellDataAccessor) synced).sighmonk$learnedSpellData();
        if (learned.learnedSpells.add(spell.getSpellResource())) {
            synced.doSync();
        }
    }

    public static void forget(Player player, ResourceLocation spell) {
        SyncedSpellData synced = MagicData.getPlayerMagicData(player).getSyncedData();
        LearnedSpellData learned = ((SyncedSpellDataAccessor) synced).sighmonk$learnedSpellData();
        if (learned.learnedSpells.remove(spell)) {
            synced.doSync();
        }
    }

    private static Set<ResourceLocation> parse(List<? extends String> raw) {
        if (raw.isEmpty()) {
            return Set.of();
        }
        Set<ResourceLocation> ids = new HashSet<>();
        for (String value : raw) {
            ResourceLocation id = ResourceLocation.tryParse(value);
            if (id == null) {
                SighmonkSpellsGear.LOGGER.warn("Ignoring invalid gated spell id '{}'", value);
                continue;
            }
            if (SpellRegistry.REGISTRY != null && SpellRegistry.REGISTRY.get(id) == null) {
                SighmonkSpellsGear.LOGGER.warn("Gated spell '{}' is not registered", value);
            }
            ids.add(id);
        }
        return Set.copyOf(ids);
    }

    private static final class Serializer implements IAttachmentSerializer<CompoundTag, SpellUnlockState> {
        @Override
        public SpellUnlockState read(IAttachmentHolder holder, CompoundTag tag, HolderLookup.Provider provider) {
            return SpellUnlockState.fromTag(tag);
        }

        @Override
        public CompoundTag write(SpellUnlockState state, HolderLookup.Provider provider) {
            return state.toTag();
        }
    }

    private SpellUnlocks() {
    }
}
