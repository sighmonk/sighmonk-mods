package dev.sighmonk.spellsgear.gear;

import dev.sighmonk.spellsgear.SighmonkSpellsGear;

import io.redspace.ironsspellbooks.api.registry.AttributeRegistry;
import io.redspace.ironsspellbooks.item.weapons.AttributeContainer;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.ArrayList;
import java.util.List;

public final class ModItems {
    public static final DeferredRegister.Items ITEMS =
            DeferredRegister.createItems(SighmonkSpellsGear.MOD_ID);

    public static final int BOOK_SLOTS = 12;

    /**
     * A signature grimoire is the reward at the top of a class: EPIC in
     * {@code docs/item-tiers.md}, together with the Dragon Crystals the only EPIC items.
     */
    private static final Rarity GRIMOIRE_RARITY = Rarity.EPIC;

    public static final DeferredItem<SignatureSpellBook> FIGHTER_GRIMOIRE =
            book("fighter_grimoire", ModItems::fighterAttributes);
    public static final DeferredItem<SignatureSpellBook> ARTILLERY_GRIMOIRE =
            book("artillery_grimoire", ModItems::artilleryAttributes);
    public static final DeferredItem<SignatureSpellBook> JUGGERNAUT_GRIMOIRE =
            book("juggernaut_grimoire", ModItems::juggernautAttributes);
    public static final DeferredItem<SignatureSpellBook> SKIRMISHER_GRIMOIRE =
            book("skirmisher_grimoire", ModItems::skirmisherAttributes);
    public static final DeferredItem<SignatureSpellBook> GUNNER_GRIMOIRE =
            book("gunner_grimoire", ModItems::gunnerAttributes);
    public static final DeferredItem<SignatureSpellBook> MARKSMAN_GRIMOIRE =
            book("marksman_grimoire", ModItems::marksmanAttributes);
    public static final DeferredItem<SignatureSpellBook> SPELLSLINGER_GRIMOIRE =
            book("spellslinger_grimoire", ModItems::spellslingerAttributes);
    public static final DeferredItem<SignatureSpellBook> ARCHMAGE_GRIMOIRE =
            book("archmage_grimoire", ModItems::archmageAttributes);

    public static final List<DeferredItem<SignatureSpellBook>> BOOKS = List.of(
            FIGHTER_GRIMOIRE,
            ARTILLERY_GRIMOIRE,
            JUGGERNAUT_GRIMOIRE,
            SKIRMISHER_GRIMOIRE,
            GUNNER_GRIMOIRE,
            MARKSMAN_GRIMOIRE,
            SPELLSLINGER_GRIMOIRE,
            ARCHMAGE_GRIMOIRE);

    private static DeferredItem<SignatureSpellBook> book(String id, AttributeList attributes) {
        return ITEMS.register(id, () -> new SignatureSpellBook(
                BOOK_SLOTS,
                new Item.Properties().stacksTo(1).rarity(GRIMOIRE_RARITY).fireResistant(),
                "tooltip.sighmonk_spells_gear." + id + ".flavour",
                attributes.build()));
    }

    private static AttributeContainer[] fighterAttributes() {
        List<AttributeContainer> attributes = new ArrayList<>();
        attributes.add(percent(AttributeRegistry.SUMMON_DAMAGE, 0.15));
        attributes.add(percent(AttributeRegistry.SPELL_RESIST, 0.10));
        return done(attributes);
    }

    private static AttributeContainer[] artilleryAttributes() {
        List<AttributeContainer> attributes = new ArrayList<>();
        attributes.add(percent(AttributeRegistry.SPELL_POWER, 0.10));
        attributes.add(flat(AttributeRegistry.MAX_MANA, 200));
        return done(attributes);
    }

    private static AttributeContainer[] juggernautAttributes() {
        List<AttributeContainer> attributes = new ArrayList<>();
        attributes.add(percent(AttributeRegistry.SPELL_RESIST, 0.15));
        attributes.add(flat(Attributes.MAX_HEALTH, 4));
        return done(attributes);
    }

    private static AttributeContainer[] skirmisherAttributes() {
        List<AttributeContainer> attributes = new ArrayList<>();
        attributes.add(percent(AttributeRegistry.CAST_TIME_REDUCTION, 0.10));
        attributes.add(percent(Attributes.MOVEMENT_SPEED, 0.05));
        return done(attributes);
    }

    private static AttributeContainer[] gunnerAttributes() {
        List<AttributeContainer> attributes = new ArrayList<>();
        optional(attributes, "irons_artifice", "irons_artifice:fire_rate", 0.10);
        optional(attributes, "irons_artifice", "irons_artifice:reload_speed_multiplier", 0.15);
        return done(attributes);
    }

    private static AttributeContainer[] marksmanAttributes() {
        List<AttributeContainer> attributes = new ArrayList<>();
        optional(attributes, "apothic_attributes", "apothic_attributes:draw_speed", 0.10);
        optional(attributes, "apothic_attributes", "apothic_attributes:arrow_damage", 0.10);
        return done(attributes);
    }

    private static AttributeContainer[] spellslingerAttributes() {
        List<AttributeContainer> attributes = new ArrayList<>();
        attributes.add(percent(AttributeRegistry.COOLDOWN_REDUCTION, 0.10));
        attributes.add(percent(AttributeRegistry.MANA_REGEN, 0.10));
        return done(attributes);
    }

    private static AttributeContainer[] archmageAttributes() {
        List<AttributeContainer> attributes = new ArrayList<>();
        attributes.add(percent(AttributeRegistry.SPELL_POWER, 0.15));
        attributes.add(flat(AttributeRegistry.MAX_MANA, 250));
        return done(attributes);
    }

    private static AttributeContainer percent(Holder<Attribute> attribute, double value) {
        return new AttributeContainer(attribute, value, AttributeModifier.Operation.ADD_MULTIPLIED_BASE);
    }

    private static AttributeContainer flat(Holder<Attribute> attribute, double value) {
        return new AttributeContainer(attribute, value, AttributeModifier.Operation.ADD_VALUE);
    }

    private static void optional(List<AttributeContainer> attributes, String modId, String attributeId,
                                 double value) {
        if (!ModList.get().isLoaded(modId)) {
            return;
        }
        ResourceLocation location = ResourceLocation.parse(attributeId);
        BuiltInRegistries.ATTRIBUTE
                .getHolder(ResourceKey.create(Registries.ATTRIBUTE, location))
                .ifPresent(attribute -> attributes.add(
                        new AttributeContainer(attribute, value,
                                AttributeModifier.Operation.ADD_MULTIPLIED_BASE)));
    }

    private static AttributeContainer[] done(List<AttributeContainer> attributes) {
        return attributes.toArray(AttributeContainer[]::new);
    }

    public static void register(IEventBus modEventBus) {
        ITEMS.register(modEventBus);
    }

    private ModItems() {
    }

    @FunctionalInterface
    private interface AttributeList {
        AttributeContainer[] build();
    }
}
