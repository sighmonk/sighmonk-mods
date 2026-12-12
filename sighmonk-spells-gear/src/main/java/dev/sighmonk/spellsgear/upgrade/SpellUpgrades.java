package dev.sighmonk.spellsgear.upgrade;

import dev.sighmonk.spellsgear.SighmonkSpellsGear;
import io.redspace.ironsspellbooks.api.spells.AbstractSpell;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.attachment.IAttachmentHolder;
import net.neoforged.neoforge.attachment.IAttachmentSerializer;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

/**
 * Per-player spell modifiers and the attachment that carries them.
 *
 * <p>The attachment is synced to its owner and copied on death, so a client tooltip uses the same
 * numbers the server does and a death or relog keeps the values.
 */
public final class SpellUpgrades {
    private static final DeferredRegister<AttachmentType<?>> ATTACHMENT_TYPES =
            DeferredRegister.create(NeoForgeRegistries.Keys.ATTACHMENT_TYPES, SighmonkSpellsGear.MOD_ID);

    public static final DeferredHolder<AttachmentType<?>, AttachmentType<SpellUpgradeState>> STATE =
            ATTACHMENT_TYPES.register("spell_upgrades",
                    () -> AttachmentType.builder(() -> SpellUpgradeState.EMPTY)
                            .serialize(new Serializer())
                            .sync(StreamCodec.of(
                                    (RegistryFriendlyByteBuf buffer, SpellUpgradeState state) ->
                                            buffer.writeNbt(state.toTag()),
                                    buffer -> {
                                        CompoundTag tag = buffer.readNbt();
                                        return tag == null ? SpellUpgradeState.EMPTY : SpellUpgradeState.fromTag(tag);
                                    }))
                            .copyOnDeath()
                            .build());

    public static void register(IEventBus modEventBus) {
        ATTACHMENT_TYPES.register(modEventBus);
    }

    public static SpellUpgradeState get(Player player) {
        return player.getData(STATE.get());
    }

    /**
     * Stores or removes one reward's contribution. {@code count} is the number of unlocked ranks,
     * so the stored value is already stacked and a lock (count zero) leaves no residue.
     */
    public static void apply(Player player, String source, ResourceLocation spell, SpellStat stat,
            SpellModifierOperation operation, double value, int count) {
        SpellModifier modifier = count > 0
                ? new SpellModifier(spell, stat, source, operation, value * count)
                : null;
        SpellUpgradeState current = get(player);
        SpellUpgradeState next = current.withModifier(spell, stat, source, modifier);
        if (!next.modifiers().equals(current.modifiers())) {
            player.setData(STATE.get(), next);
        }
    }

    public static void removeSource(Player player, String source) {
        SpellUpgradeState current = get(player);
        SpellUpgradeState next = current.withoutSource(source);
        if (!next.modifiers().equals(current.modifiers())) {
            player.setData(STATE.get(), next);
        }
    }

    public static void clear(Player player) {
        if (!get(player).modifiers().isEmpty()) {
            player.setData(STATE.get(), SpellUpgradeState.EMPTY);
        }
    }

    /** Re-sends the attachment to its client, which respawn does not do on its own. */
    public static void resync(ServerPlayer player) {
        player.setData(STATE.get(), get(player));
    }

    public static int applyMana(Player player, AbstractSpell spell, int base) {
        return applyInt(player, spell, SpellStat.MANA, base);
    }

    public static int applyCooldown(Player player, AbstractSpell spell, int base) {
        return applyInt(player, spell, SpellStat.COOLDOWN, base);
    }

    public static int applyCastTime(Player player, AbstractSpell spell, int base) {
        return applyInt(player, spell, SpellStat.CAST_TIME, base);
    }

    public static float applyPower(Player player, AbstractSpell spell, float base) {
        return (float) get(player).apply(spell.getSpellResource(), SpellStat.POWER, base);
    }

    private static int applyInt(Player player, AbstractSpell spell, SpellStat stat, int base) {
        return (int) Math.round(get(player).apply(spell.getSpellResource(), stat, base));
    }

    private static final class Serializer implements IAttachmentSerializer<CompoundTag, SpellUpgradeState> {
        @Override
        public SpellUpgradeState read(IAttachmentHolder holder, CompoundTag tag, HolderLookup.Provider provider) {
            return SpellUpgradeState.fromTag(tag);
        }

        @Override
        public CompoundTag write(SpellUpgradeState state, HolderLookup.Provider provider) {
            return state.toTag();
        }
    }

    private SpellUpgrades() {
    }
}
