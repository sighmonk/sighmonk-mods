package dev.sighmonk.spells;

import com.mojang.logging.LogUtils;
import dev.sighmonk.spells.effect.AllForOneEffect;
import dev.sighmonk.spells.effect.RangedBuffEffect;
import dev.sighmonk.spells.effect.TauntEffect;
import dev.sighmonk.spells.spell.AllForOneSpell;
import dev.sighmonk.spells.spell.CastleSpell;
import dev.sighmonk.spells.spell.MarksmansFocusSpell;
import dev.sighmonk.spells.spell.PiercingVolleySpell;
import dev.sighmonk.spells.spell.SteadyAimSpell;
import dev.sighmonk.spells.spell.TauntSpell;
import io.redspace.ironsspellbooks.api.registry.SpellRegistry;
import io.redspace.ironsspellbooks.api.spells.AbstractSpell;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.effect.MobEffect;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import org.slf4j.Logger;

@Mod(SighmonkSpells.MOD_ID)
public final class SighmonkSpells {
    public static final String MOD_ID = "sighmonk_spells";
    public static final Logger LOGGER = LogUtils.getLogger();

    public static final DeferredRegister<AbstractSpell> SPELLS =
            DeferredRegister.create(SpellRegistry.SPELL_REGISTRY_KEY, MOD_ID);
    public static final DeferredRegister<MobEffect> EFFECTS =
            DeferredRegister.create(BuiltInRegistries.MOB_EFFECT, MOD_ID);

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

    public static final DeferredHolder<AbstractSpell, MarksmansFocusSpell> MARKSMANS_FOCUS =
            SPELLS.register("marksmans_focus", MarksmansFocusSpell::new);
    public static final DeferredHolder<AbstractSpell, SteadyAimSpell> STEADY_AIM =
            SPELLS.register("steady_aim", SteadyAimSpell::new);
    public static final DeferredHolder<AbstractSpell, PiercingVolleySpell> PIERCING_VOLLEY =
            SPELLS.register("piercing_volley", PiercingVolleySpell::new);

    public SighmonkSpells(IEventBus modEventBus, net.neoforged.fml.ModContainer modContainer) {
        SPELLS.register(modEventBus);
        EFFECTS.register(modEventBus);
        modContainer.registerConfig(net.neoforged.fml.config.ModConfig.Type.COMMON,
                SighmonkSpellsConfig.SPEC);
        LOGGER.info("Sighmonk Spells loaded");
    }
}
