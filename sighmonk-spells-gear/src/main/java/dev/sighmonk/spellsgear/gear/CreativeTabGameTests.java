package dev.sighmonk.spellsgear.gear;

import dev.sighmonk.spellsgear.SighmonkSpellsGear;
import java.util.List;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.CreativeModeTabRegistry;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(SighmonkSpellsGear.MOD_ID)
@PrefixGameTestTemplate(false)
@EventBusSubscriber(modid = SighmonkSpellsGear.MOD_ID)
public final class CreativeTabGameTests {
    @SubscribeEvent
    public static void register(RegisterGameTestsEvent event) {
        event.register(CreativeTabGameTests.class);
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void itemsTabSortsAfterVanilla(GameTestHelper helper) {
        List<CreativeModeTab> sorted = CreativeModeTabRegistry.getSortedCreativeModeTabs();
        CreativeModeTab itemsTab = SighmonkSpellsGear.ITEMS_TAB.get();
        CreativeModeTab vanillaEnd = BuiltInRegistries.CREATIVE_MODE_TAB.get(CreativeModeTabs.SPAWN_EGGS);

        int tabIndex = sorted.indexOf(itemsTab);
        int lastVanillaIndex = sorted.indexOf(vanillaEnd);
        helper.assertTrue(lastVanillaIndex >= 0, "minecraft:spawn_eggs is missing from the sorted tabs");
        helper.assertTrue(tabIndex > lastVanillaIndex,
                SighmonkSpellsGear.MOD_ID + ":items sorts at " + tabIndex
                        + ", before the last vanilla tab at " + lastVanillaIndex);
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void itemsTabHoldsEveryGrimoire(GameTestHelper helper) {
        CreativeModeTab itemsTab = SighmonkSpellsGear.ITEMS_TAB.get();
        itemsTab.buildContents(new CreativeModeTab.ItemDisplayParameters(
                FeatureFlags.DEFAULT_FLAGS, true, helper.getLevel().registryAccess()));
        List<ItemStack> contents = List.copyOf(itemsTab.getDisplayItems());
        for (var book : ModItems.BOOKS) {
            helper.assertTrue(contents.stream().anyMatch(stack -> stack.is(book.get())),
                    book.getId() + " is missing from the creative tab");
        }
        helper.succeed();
    }

    private CreativeTabGameTests() {
    }
}
