package dev.sighmonk.spellsgear.gear.unlock;

import dev.sighmonk.spellsgear.gear.ModItems;
import dev.sighmonk.spellsgear.SighmonkSpellsGear;
import java.util.List;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(SighmonkSpellsGear.MOD_ID)
@PrefixGameTestTemplate(false)
@EventBusSubscriber(modid = SighmonkSpellsGear.MOD_ID)
public final class ItemUnlockGameTests {
    @SubscribeEvent
    public static void register(RegisterGameTestsEvent event) {
        event.register(ItemUnlockGameTests.class);
    }

    @GameTest(template = "empty", timeoutTicks = 40)
    public static void grantIsIdempotentAndRespecRemoves(GameTestHelper helper) {
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        Item book = ModItems.JUGGERNAUT_GRIMOIRE.get();

        ItemUnlocks.apply(player, "node/a", book, 1, true);
        helper.assertTrue(count(player, book) == 1, "the first unlock did not grant exactly one book");

        ItemUnlocks.apply(player, "node/a", book, 1, true);
        helper.assertTrue(count(player, book) == 1, "a reward re-evaluation duplicated the book");

        ItemUnlocks.apply(player, "node/a", book, 1, false);
        helper.assertTrue(count(player, book) == 0, "locking the node left the book behind");

        ItemUnlocks.apply(player, "node/a", book, 1, true);
        helper.assertTrue(count(player, book) == 1, "re-picking the node did not restore one book");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void grantsSurviveSerialization(GameTestHelper helper) {
        ResourceLocation item = ResourceLocation.parse("sighmonk_spells_gear:juggernaut_grimoire");
        ItemUnlockState state = new ItemUnlockState(List.of(
                new ItemGrant(item, "node/a"),
                new ItemGrant(item, "node/b")));

        ItemUnlockState reloaded = ItemUnlockState.fromTag(state.toTag());
        helper.assertTrue(reloaded.grants().equals(state.grants()), "grants did not survive a save/load");

        ItemUnlockState locked = reloaded.withoutSource("node/a");
        helper.assertTrue(locked.hasGrant(item), "removing one source revoked the item");
        helper.assertTrue(reloaded.itemsLostBy("node/a").isEmpty(),
                "losing one of two grants would remove the item");
        helper.assertTrue(locked.itemsLostBy("node/b").contains(item),
                "losing the last grant would not remove the item");
        helper.assertTrue(!locked.withoutSource("node/b").hasGrant(item),
                "removing every source kept the item");
        helper.succeed();
    }

    private static int count(Player player, Item item) {
        int found = 0;
        for (ItemStack stack : player.getInventory().items) {
            if (!stack.isEmpty() && stack.is(item)) {
                found += stack.getCount();
            }
        }
        for (ItemStack stack : player.getInventory().offhand) {
            if (!stack.isEmpty() && stack.is(item)) {
                found += stack.getCount();
            }
        }
        return found;
    }

    private ItemUnlockGameTests() {
    }
}
