package dev.sighmonk.spellsgear.upgrade;

import dev.sighmonk.spellsgear.SighmonkSpellsGear;
import io.redspace.ironsspellbooks.api.magic.MagicData;
import io.redspace.ironsspellbooks.api.registry.SpellRegistry;
import io.redspace.ironsspellbooks.api.spells.AbstractSpell;
import io.redspace.ironsspellbooks.api.spells.CastResult;
import io.redspace.ironsspellbooks.api.spells.CastSource;
import io.redspace.ironsspellbooks.capabilities.magic.MagicManager;
import java.util.List;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.GameType;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(SighmonkSpellsGear.MOD_ID)
@PrefixGameTestTemplate(false)
@EventBusSubscriber(modid = SighmonkSpellsGear.MOD_ID)
public final class SpellUpgradeGameTests {
    @SubscribeEvent
    public static void register(RegisterGameTestsEvent event) {
        event.register(SpellUpgradeGameTests.class);
    }

    @GameTest(template = "empty", timeoutTicks = 40)
    public static void cooldownIsPerPlayerAndStacks(GameTestHelper helper) {
        AbstractSpell dash = SpellRegistry.getSpell(ResourceLocation.parse("irons_spellbooks:burning_dash"));
        helper.assertTrue(dash != SpellRegistry.none(), "burning_dash is not registered");

        Player owner = helper.makeMockPlayer(GameType.SURVIVAL);
        Player other = helper.makeMockPlayer(GameType.SURVIVAL);
        int base = MagicManager.getEffectiveSpellCooldown(dash, owner, CastSource.SPELLBOOK);
        helper.assertTrue(base > SpellStat.MIN_COOLDOWN_TICKS, "burning_dash has no cooldown: " + base);

        SpellUpgrades.apply(owner, "node/cooldown", dash.getSpellResource(), SpellStat.COOLDOWN,
                SpellModifierOperation.MULTIPLY_TOTAL, -0.15, 1);
        int oneRank = MagicManager.getEffectiveSpellCooldown(dash, owner, CastSource.SPELLBOOK);
        helper.assertTrue(oneRank == Math.round(base * 0.85), "one rank gave " + oneRank + " instead of 85% of " + base);
        helper.assertTrue(MagicManager.getEffectiveSpellCooldown(dash, other, CastSource.SPELLBOOK) == base,
                "another player's cooldown changed");

        SpellUpgrades.apply(owner, "node/cooldown", dash.getSpellResource(), SpellStat.COOLDOWN,
                SpellModifierOperation.MULTIPLY_TOTAL, -0.15, 2);
        int twoRanks = MagicManager.getEffectiveSpellCooldown(dash, owner, CastSource.SPELLBOOK);
        helper.assertTrue(twoRanks == Math.round(base * 0.70), "two ranks gave " + twoRanks + " instead of 70% of " + base);

        SpellUpgrades.removeSource(owner, "node/cooldown");
        helper.assertTrue(MagicManager.getEffectiveSpellCooldown(dash, owner, CastSource.SPELLBOOK) == base,
                "locking the node did not restore the cooldown");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 40)
    public static void reducedManaMakesTheSpellCastable(GameTestHelper helper) {
        AbstractSpell spell = SpellRegistry.getEnabledSpells().stream()
                .filter(candidate -> !candidate.requiresLearning() && candidate.getManaCost(1) >= 20)
                .findFirst().orElse(null);
        helper.assertTrue(spell != null, "no castable spell with a mana cost was found");

        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        int baseCost = spell.getManaCost(1);
        MagicData magicData = MagicData.getPlayerMagicData(player);
        magicData.setMana(baseCost * 0.75f);

        CastResult before = spell.canBeCastedBy(1, CastSource.SPELLBOOK, magicData, player);
        helper.assertTrue(!before.isSuccess(), "the spell was castable below its undiscounted cost: " + before.message);

        SpellUpgrades.apply(player, "node/mana", spell.getSpellResource(), SpellStat.MANA,
                SpellModifierOperation.MULTIPLY_TOTAL, -0.5, 1);
        CastResult after = spell.canBeCastedBy(1, CastSource.SPELLBOOK, magicData, player);
        helper.assertTrue(after.isSuccess(), "the mana discount was not applied: " + after.message);
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 40)
    public static void castTimeAndPowerAreModified(GameTestHelper helper) {
        AbstractSpell castSpell = SpellRegistry.getEnabledSpells().stream()
                .filter(candidate -> candidate.getCastTime(1) > 0)
                .findFirst().orElse(null);
        helper.assertTrue(castSpell != null, "no spell with a cast time was found");

        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        int baseCastTime = castSpell.getEffectiveCastTime(1, player);
        SpellUpgrades.apply(player, "node/cast", castSpell.getSpellResource(), SpellStat.CAST_TIME,
                SpellModifierOperation.MULTIPLY_TOTAL, -0.5, 1);
        helper.assertTrue(castSpell.getEffectiveCastTime(1, player) == Math.round(baseCastTime * 0.5),
                "cast time was not halved");

        float basePower = castSpell.getSpellPower(1, player);
        helper.assertTrue(basePower > 0, "the test spell has no power");
        SpellUpgrades.apply(player, "node/power", castSpell.getSpellResource(), SpellStat.POWER,
                SpellModifierOperation.MULTIPLY_TOTAL, 0.1, 1);
        helper.assertTrue(Math.abs(castSpell.getSpellPower(1, player) - basePower * 1.1f) < 0.001f,
                "spell power was not increased by 10%");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void valuesAreClampedAwayFromZero(GameTestHelper helper) {
        ResourceLocation spell = ResourceLocation.parse("irons_spellbooks:fireball");
        double cooldown = SpellStat.COOLDOWN.apply(100,
                List.of(modifier(spell, SpellStat.COOLDOWN, SpellModifierOperation.ADDITION, -10)));
        helper.assertTrue(cooldown == SpellStat.MIN_COOLDOWN_TICKS, "cooldown dropped to " + cooldown);

        double castTime = SpellStat.CAST_TIME.apply(20,
                List.of(modifier(spell, SpellStat.CAST_TIME, SpellModifierOperation.ADDITION, -10)));
        helper.assertTrue(castTime == 1, "cast time dropped to " + castTime);

        double mana = SpellStat.MANA.apply(50,
                List.of(modifier(spell, SpellStat.MANA, SpellModifierOperation.MULTIPLY_TOTAL, -1)));
        helper.assertTrue(mana == 0, "mana cost was not clamped: " + mana);
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void stateSurvivesSerialization(GameTestHelper helper) {
        AbstractSpell dash = SpellRegistry.getSpell(ResourceLocation.parse("irons_spellbooks:burning_dash"));
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        SpellUpgrades.apply(player, "node/cooldown", dash.getSpellResource(), SpellStat.COOLDOWN,
                SpellModifierOperation.MULTIPLY_TOTAL, -0.15, 1);

        SpellUpgradeState state = SpellUpgrades.get(player);
        CompoundTag tag = state.toTag();
        SpellUpgradeState reloaded = SpellUpgradeState.fromTag(tag);
        helper.assertTrue(reloaded.modifiers().equals(state.modifiers()), "modifiers did not survive a save/load");
        helper.succeed();
    }

    private static SpellModifier modifier(ResourceLocation spell, SpellStat stat,
            SpellModifierOperation operation, double value) {
        return new SpellModifier(spell, stat, "test", operation, value);
    }

    private SpellUpgradeGameTests() {
    }
}
