package dev.sighmonk.spellsgear.gear;

import dev.sighmonk.spellsgear.SighmonkSpellsGear;
import java.util.List;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.registries.DeferredItem;

@GameTestHolder(SighmonkSpellsGear.MOD_ID)
@PrefixGameTestTemplate(false)
@EventBusSubscriber(modid = SighmonkSpellsGear.MOD_ID)
public final class GrimoireRecipeGameTests {
    private static final String DRAGONSKIN = "irons_spellbooks:dragonskin";
    private static final String ARCANE_ESSENCE = "irons_spellbooks:arcane_essence";
    private static final String RUINED_BOOK = "irons_spellbooks:ruined_book";

    private static final List<ExpectedRecipe> RECIPES = List.of(
            new ExpectedRecipe("fighter_grimoire", ModItems.FIGHTER_GRIMOIRE,
                    "irons_spellbooks:blood_rune"),
            new ExpectedRecipe("artillery_grimoire", ModItems.ARTILLERY_GRIMOIRE,
                    "irons_spellbooks:fire_rune"),
            new ExpectedRecipe("juggernaut_grimoire", ModItems.JUGGERNAUT_GRIMOIRE,
                    "irons_spellbooks:blood_rune"),
            new ExpectedRecipe("skirmisher_grimoire", ModItems.SKIRMISHER_GRIMOIRE,
                    "irons_spellbooks:holy_rune"),
            new ExpectedRecipe("gunner_grimoire", ModItems.GUNNER_GRIMOIRE,
                    "irons_spellbooks:lightning_rune"),
            new ExpectedRecipe("marksman_grimoire", ModItems.MARKSMAN_GRIMOIRE,
                    "irons_spellbooks:nature_rune"),
            new ExpectedRecipe("spellslinger_grimoire", ModItems.SPELLSLINGER_GRIMOIRE,
                    "irons_spellbooks:ender_rune"),
            new ExpectedRecipe("archmage_grimoire", ModItems.ARCHMAGE_GRIMOIRE,
                    "irons_spellbooks:ender_rune"));

    @SubscribeEvent
    public static void register(RegisterGameTestsEvent event) {
        event.register(GrimoireRecipeGameTests.class);
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void recipesArePostDragon(GameTestHelper helper) {
        for (ExpectedRecipe expected : RECIPES) {
            RecipeHolder<?> holder = helper.getLevel().getRecipeManager()
                    .byKey(ResourceLocation.fromNamespaceAndPath(SighmonkSpellsGear.MOD_ID, expected.id()))
                    .orElse(null);
            helper.assertTrue(holder != null, expected.id() + " recipe is missing");
            helper.assertTrue(holder.value() instanceof CraftingRecipe,
                    expected.id() + " is not a crafting recipe");

            CraftingRecipe recipe = (CraftingRecipe) holder.value();
            helper.assertTrue(
                    recipe.getResultItem(helper.getLevel().registryAccess()).is(expected.book().get()),
                    expected.id() + " does not produce its grimoire");
            assertCount(helper, recipe.getIngredients(), DRAGONSKIN, 4, expected.id());
            assertCount(helper, recipe.getIngredients(), ARCANE_ESSENCE, 2, expected.id());
            assertCount(helper, recipe.getIngredients(), RUINED_BOOK, 1, expected.id());
            assertCount(helper, recipe.getIngredients(), expected.rune(), 2, expected.id());
        }
        helper.succeed();
    }

    private static void assertCount(GameTestHelper helper, List<Ingredient> ingredients, String id,
                                    int expected, String recipe) {
        Item item = BuiltInRegistries.ITEM.get(ResourceLocation.parse(id));
        int found = 0;
        for (Ingredient ingredient : ingredients) {
            if (ingredient.test(new ItemStack(item))) {
                found++;
            }
        }
        helper.assertTrue(found == expected,
                recipe + " uses " + found + " of " + id + " instead of " + expected);
    }

    private GrimoireRecipeGameTests() {
    }

    private record ExpectedRecipe(String id, DeferredItem<SignatureSpellBook> book, String rune) {
    }
}
