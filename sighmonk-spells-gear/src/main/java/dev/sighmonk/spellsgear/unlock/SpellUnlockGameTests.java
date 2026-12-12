package dev.sighmonk.spellsgear.unlock;

import dev.sighmonk.spellsgear.SighmonkSpellsGear;
import dev.sighmonk.spellsgear.SighmonkSpellsConfig;
import io.redspace.ironsspellbooks.api.registry.SpellRegistry;
import io.redspace.ironsspellbooks.api.spells.AbstractSpell;
import java.util.List;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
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
public final class SpellUnlockGameTests {
    @SubscribeEvent
    public static void register(RegisterGameTestsEvent event) {
        event.register(SpellUnlockGameTests.class);
    }

    @GameTest(template = "empty", timeoutTicks = 40)
    public static void gatedSpellNeedsASkillGrant(GameTestHelper helper) {
        AbstractSpell dash = SpellRegistry.getSpell(ResourceLocation.parse("irons_spellbooks:burning_dash"));
        helper.assertTrue(dash != SpellRegistry.none(), "burning_dash is not registered");

        List<? extends String> previous = List.copyOf(SighmonkSpellsConfig.GATED_SPELLS.get());
        SighmonkSpellsConfig.GATED_SPELLS.set(List.of(dash.getSpellResource().toString()));
        try {
            helper.assertTrue(dash.requiresLearning(), "the configured spell does not require learning");
            Player player = helper.makeMockPlayer(GameType.SURVIVAL);
            helper.assertFalse(dash.isLearned(player), "the gated spell started learned");

            SpellUnlocks.apply(player, "node/a", dash, 1);
            helper.assertTrue(dash.isLearned(player), "granting the node did not learn the spell");

            SpellUnlocks.apply(player, "node/a", dash, 1);
            SpellUnlocks.apply(player, "node/b", dash, 1);
            SpellUnlocks.apply(player, "node/a", dash, 0);
            helper.assertTrue(dash.isLearned(player), "losing one of two grants forgot the spell");

            SpellUnlocks.apply(player, "node/b", dash, 0);
            helper.assertFalse(dash.isLearned(player), "losing the last grant left the spell learned");
        } finally {
            SighmonkSpellsConfig.GATED_SPELLS.set(previous);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void grantsSurviveSerialization(GameTestHelper helper) {
        ResourceLocation spell = ResourceLocation.parse("irons_spellbooks:fireball");
        SpellUnlockState state = new SpellUnlockState(List.of(
                new SpellGrant(spell, "node/a"),
                new SpellGrant(spell, "node/b")));

        SpellUnlockState reloaded = SpellUnlockState.fromTag(state.toTag());
        helper.assertTrue(reloaded.grants().equals(state.grants()), "grants did not survive a save/load");

        SpellUnlockState locked = reloaded.withoutSource("node/a");
        helper.assertTrue(locked.hasGrant(spell), "removing one source revoked the spell");
        helper.assertTrue(!locked.withoutSource("node/b").hasGrant(spell), "removing every source kept the spell");
        helper.succeed();
    }

    private SpellUnlockGameTests() {
    }
}
