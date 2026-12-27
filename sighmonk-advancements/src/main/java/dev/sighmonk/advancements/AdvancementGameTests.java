package dev.sighmonk.advancements;

import com.mojang.authlib.GameProfile;
import java.util.UUID;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ClientInformation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stats;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;
import net.neoforged.neoforge.event.entity.player.AdvancementEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(SighmonkAdvancements.MOD_ID)
@PrefixGameTestTemplate(false)
@EventBusSubscriber(modid = SighmonkAdvancements.MOD_ID)
public final class AdvancementGameTests {
    @SubscribeEvent
    public static void register(RegisterGameTestsEvent event) {
        event.register(AdvancementGameTests.class);
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void customStatsAreRegistered(GameTestHelper helper) {
        ResourceLocation cycle = ResourceLocation.fromNamespaceAndPath(SighmonkAdvancements.MOD_ID, "advancement_cycle");
        ResourceLocation total = ResourceLocation.fromNamespaceAndPath(SighmonkAdvancements.MOD_ID, "advancements");

        // MappedRegistry keys values by identity, so Stats.CUSTOM.get must receive the
        // registered ResourceLocation instance, exactly as AdvancementCounter does.
        ResourceLocation cycleValue = ModStats.CYCLE.get();
        ResourceLocation totalValue = ModStats.ADVANCEMENTS.get();
        helper.assertTrue(ModStats.CYCLE.getId().equals(cycle),
                "advancement_cycle id changed to " + ModStats.CYCLE.getId());
        helper.assertTrue(ModStats.ADVANCEMENTS.getId().equals(total),
                "advancements id changed to " + ModStats.ADVANCEMENTS.getId());
        helper.assertTrue(BuiltInRegistries.CUSTOM_STAT.containsKey(cycleValue),
                "the advancement_cycle custom stat is not registered");
        helper.assertTrue(BuiltInRegistries.CUSTOM_STAT.containsKey(totalValue),
                "the advancements custom stat is not registered");
        helper.assertTrue(Stats.CUSTOM.get(cycleValue) != null, "Stats.CUSTOM.get(advancement_cycle) returned null");
        helper.assertTrue(Stats.CUSTOM.get(totalValue) != null, "Stats.CUSTOM.get(advancements) returned null");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 40)
    public static void cycleCountsClaimsAndKeepsExcess(GameTestHelper helper) {
        ServerPlayer player = new ServerPlayer(helper.getLevel().getServer(), helper.getLevel(),
                new GameProfile(UUID.randomUUID(), "test-mock-player"), ClientInformation.createDefault());
        CompoundTag data = player.getPersistentData();
        data.putBoolean(AdvancementCounter.INIT_KEY, true);
        data.putInt(AdvancementCounter.KEY, 0);
        data.putInt(AdvancementCounter.BUFFER_KEY, 0);
        data.putInt(AdvancementCounter.CLAIMED_KEY, 0);

        AdvancementHolder holder = displayedAdvancement(helper);
        AdvancementEvent.AdvancementEarnEvent event = new AdvancementEvent.AdvancementEarnEvent(player, holder);
        for (int i = 0; i < 30; i++) {
            AdvancementCounter.onAdvancementEarned(event);
        }
        helper.assertTrue(AdvancementCounter.cycle(player) == AdvancementCounter.CYCLE_SIZE,
                "cycle is not capped at " + AdvancementCounter.CYCLE_SIZE);
        helper.assertTrue(statValue(player, ModStats.CYCLE.get()) == AdvancementCounter.CYCLE_SIZE,
                "advancement_cycle stat is " + statValue(player, ModStats.CYCLE.get()));
        helper.assertTrue(statValue(player, ModStats.ADVANCEMENTS.get()) == 30,
                "advancements stat is " + statValue(player, ModStats.ADVANCEMENTS.get()));

        helper.assertTrue(AdvancementCounter.claimCycle(player), "claim refused with a full cycle");
        helper.assertTrue(AdvancementCounter.cycle(player) == 5,
                "excess past 25 was lost: " + AdvancementCounter.cycle(player));
        helper.assertTrue(statValue(player, ModStats.CYCLE.get()) == 5,
                "the cycle stat did not follow the claim");
        helper.assertTrue(!AdvancementCounter.claimCycle(player),
                "a second claim succeeded with only 5 advancements");

        for (int i = 0; i < 20; i++) {
            AdvancementCounter.onAdvancementEarned(event);
        }
        helper.assertTrue(AdvancementCounter.claimCycle(player), "claim refused after another full cycle");
        helper.assertTrue(AdvancementCounter.cycle(player) == 0, "cycle did not reset after claim");
        helper.assertTrue(data.getInt(AdvancementCounter.CLAIMED_KEY) == 2,
                "claimed cycle count is " + data.getInt(AdvancementCounter.CLAIMED_KEY));
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void countsSkipsRecipeAdvancements(GameTestHelper helper) {
        AdvancementHolder displayed = null;
        AdvancementHolder recipe = null;
        for (AdvancementHolder holder : helper.getLevel().getServer().getAdvancements().getAllAdvancements()) {
            if (holder.id().getPath().startsWith("recipes/")) {
                recipe = holder;
            } else if (displayed == null && AdvancementCounter.counts(holder)) {
                displayed = holder;
            }
        }
        helper.assertTrue(displayed != null, "no displayed advancement loaded");
        helper.assertTrue(recipe != null, "no recipe advancement loaded");
        helper.assertTrue(AdvancementCounter.counts(displayed),
                "a displayed advancement is not counted: " + displayed.id());
        helper.assertTrue(!AdvancementCounter.counts(recipe),
                "a recipe advancement is counted: " + recipe.id());
        helper.succeed();
    }

    private static AdvancementHolder displayedAdvancement(GameTestHelper helper) {
        for (AdvancementHolder holder : helper.getLevel().getServer().getAdvancements().getAllAdvancements()) {
            if (AdvancementCounter.counts(holder)) {
                return holder;
            }
        }
        throw new IllegalStateException("no displayed advancement loaded");
    }

    private static int statValue(ServerPlayer player, ResourceLocation id) {
        return player.getStats().getValue(Stats.CUSTOM.get(id));
    }

    private AdvancementGameTests() {
    }
}
