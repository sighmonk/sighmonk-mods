package dev.sighmonk.spellsgear;

import com.mojang.logging.LogUtils;
import dev.sighmonk.spellsgear.compat.IronsArtificeCompat;
import dev.sighmonk.spellsgear.effect.AllForOneEffect;
import dev.sighmonk.spellsgear.effect.RangedBuffEffect;
import dev.sighmonk.spellsgear.effect.TauntEffect;
import dev.sighmonk.spellsgear.gear.ModItems;
import dev.sighmonk.spellsgear.gear.unlock.ItemUnlockReward;
import dev.sighmonk.spellsgear.gear.unlock.ItemUnlocks;
import dev.sighmonk.spellsgear.spell.AllForOneSpell;
import dev.sighmonk.spellsgear.spell.CastleSpell;
import dev.sighmonk.spellsgear.spell.MarksmansFocusSpell;
import dev.sighmonk.spellsgear.spell.PiercingVolleySpell;
import dev.sighmonk.spellsgear.spell.QuickHandsSpell;
import dev.sighmonk.spellsgear.spell.SteadyAimSpell;
import dev.sighmonk.spellsgear.spell.TauntSpell;
import dev.sighmonk.spellsgear.spell.TrueShotSpell;
import dev.sighmonk.spellsgear.spell.UnendingPowderSpell;
import dev.sighmonk.spellsgear.unlock.SpellUnlockReward;
import dev.sighmonk.spellsgear.unlock.SpellUnlocks;
import dev.sighmonk.spellsgear.upgrade.SpellUpgradeReward;
import dev.sighmonk.spellsgear.upgrade.SpellUpgrades;
import io.redspace.ironsspellbooks.api.registry.SpellRegistry;
import io.redspace.ironsspellbooks.api.spells.AbstractSpell;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import org.slf4j.Logger;

@Mod(SighmonkSpellsGear.MOD_ID)
public final class SighmonkSpellsGear {
    public static final String MOD_ID = "sighmonk_spells_gear";
    public static final Logger LOGGER = LogUtils.getLogger();

    public static final DeferredRegister<AbstractSpell> SPELLS =
            DeferredRegister.create(SpellRegistry.SPELL_REGISTRY_KEY, MOD_ID);
    public static final DeferredRegister<MobEffect> EFFECTS =
            DeferredRegister.create(BuiltInRegistries.MOB_EFFECT, MOD_ID);
    public static final DeferredRegister<CreativeModeTab> CREATIVE_TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, MOD_ID);

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> ITEMS_TAB =
            CREATIVE_TABS.register("items", () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup." + MOD_ID + ".items"))
                    .icon(() -> new ItemStack(ModItems.FIGHTER_GRIMOIRE.get()))
                    .displayItems((parameters, output) ->
                            ModItems.BOOKS.forEach(book -> output.accept(book.get())))
                    // The last vanilla tab comes before this one, so the tab lands on a later page.
                    .withTabsBefore(CreativeModeTabs.SPAWN_EGGS)
                    .build());

    public static final DeferredHolder<AbstractSpell, CastleSpell> CASTLE =
            SPELLS.register("castle", CastleSpell::new);
    public static final DeferredHolder<AbstractSpell, AllForOneSpell> ALL_FOR_ONE =
            SPELLS.register("all_for_one", AllForOneSpell::new);
    public static final DeferredHolder<AbstractSpell, TauntSpell> TAUNT =
            SPELLS.register("taunt", TauntSpell::new);
    public static final DeferredHolder<MobEffect, AllForOneEffect> ALL_FOR_ONE_EFFECT =
            EFFECTS.register("all_for_one", AllForOneEffect::new);
    public static final DeferredHolder<MobEffect, TauntEffect> TAUNT_EFFECT =
            EFFECTS.register("taunt", TauntEffect::new);

    public static final DeferredHolder<MobEffect, RangedBuffEffect> MARKSMANS_FOCUS_EFFECT =
            EFFECTS.register("marksmans_focus", () -> new RangedBuffEffect(0x9BCB5A));
    public static final DeferredHolder<MobEffect, RangedBuffEffect> STEADY_AIM_EFFECT =
            EFFECTS.register("steady_aim", () -> new RangedBuffEffect(0xE0B65A));
    public static final DeferredHolder<MobEffect, RangedBuffEffect> PIERCING_VOLLEY_EFFECT =
            EFFECTS.register("piercing_volley", () -> new RangedBuffEffect(0x7FB2D9));
    public static final DeferredHolder<MobEffect, RangedBuffEffect> QUICK_HANDS_EFFECT =
            EFFECTS.register("quick_hands", () -> new RangedBuffEffect(0xE0E0A0));
    public static final DeferredHolder<MobEffect, RangedBuffEffect> UNENDING_POWDER_EFFECT =
            EFFECTS.register("unending_powder", () -> new RangedBuffEffect(0xE07A3A));
    public static final DeferredHolder<MobEffect, RangedBuffEffect> TRUE_SHOT_EFFECT =
            EFFECTS.register("true_shot", () -> new RangedBuffEffect(0x6FD3A8));

    public static final DeferredHolder<AbstractSpell, MarksmansFocusSpell> MARKSMANS_FOCUS =
            SPELLS.register("marksmans_focus", MarksmansFocusSpell::new);
    public static final DeferredHolder<AbstractSpell, SteadyAimSpell> STEADY_AIM =
            SPELLS.register("steady_aim", SteadyAimSpell::new);
    public static final DeferredHolder<AbstractSpell, PiercingVolleySpell> PIERCING_VOLLEY =
            SPELLS.register("piercing_volley", PiercingVolleySpell::new);
    public static final DeferredHolder<AbstractSpell, QuickHandsSpell> QUICK_HANDS =
            SPELLS.register("quick_hands", QuickHandsSpell::new);
    public static final DeferredHolder<AbstractSpell, UnendingPowderSpell> UNENDING_POWDER =
            SPELLS.register("unending_powder", UnendingPowderSpell::new);
    public static final DeferredHolder<AbstractSpell, TrueShotSpell> TRUE_SHOT =
            SPELLS.register("true_shot", TrueShotSpell::new);

    public SighmonkSpellsGear(IEventBus modEventBus, net.neoforged.fml.ModContainer modContainer) {
        SPELLS.register(modEventBus);
        EFFECTS.register(modEventBus);
        SpellUpgrades.register(modEventBus);
        SpellUnlocks.register(modEventBus);
        ModItems.register(modEventBus);
        ItemUnlocks.register(modEventBus);
        CREATIVE_TABS.register(modEventBus);
        modContainer.registerConfig(net.neoforged.fml.config.ModConfig.Type.COMMON,
                SighmonkSpellsConfig.SPEC);
        if (ModList.get().isLoaded("puffish_skills")) {
            SpellUpgradeReward.register();
            SpellUnlockReward.register();
            ItemUnlockReward.register();
            LOGGER.info("Spell, unlock and spellbook skill rewards enabled");
        }
        if (ModList.get().isLoaded("irons_artifice")) {
            NeoForge.EVENT_BUS.register(IronsArtificeCompat.class);
            LOGGER.info("Iron's Arms 'n Artifice compatibility enabled");
        }
        LOGGER.info("Sighmonk Spells & Gear loaded");
    }
}
