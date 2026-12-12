package dev.sighmonk.tokens;

import java.util.Set;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.ShapelessRecipe;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(SighmonkTokens.MOD_ID)
@PrefixGameTestTemplate(false)
@EventBusSubscriber(modid = SighmonkTokens.MOD_ID)
public final class TokenGameTests {
    @SubscribeEvent
    public static void register(RegisterGameTestsEvent event) {
        event.register(TokenGameTests.class);
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void tokensUseTheDocumentedRarity(GameTestHelper helper) {
        helper.assertTrue(new ItemStack(ModItems.SKILL_TOKEN.get()).getRarity() == Rarity.RARE,
                "the skill token is not RARE; see docs/item-tiers.md");
        helper.assertTrue(new ItemStack(ModItems.DRAGON_TOKEN.get()).getRarity() == Rarity.RARE,
                "the dragon token is not RARE; see docs/item-tiers.md");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void eligibilityFollowsTheRuleTable(GameTestHelper helper) {
        ResourceLocation base = id("base");
        ResourceLocation melee = id("melee");
        ResourceLocation skirmisher = id("melee_skirmisher");

        helper.assertTrue(TokenCategories.isEligible(TokenConfig.defaults(), Set.of(), TokenType.SKILL, base),
                "base is not always listed");
        helper.assertTrue(!TokenCategories.isEligible(TokenConfig.defaults(), Set.of(), TokenType.SKILL, melee),
                "an untagged class is listed");
        helper.assertTrue(TokenCategories.isEligible(TokenConfig.defaults(), Set.of("sighmonk_class_melee"), TokenType.SKILL, melee),
                "a class-tagged player cannot see the class");
        helper.assertTrue(
                TokenCategories.isEligible(TokenConfig.defaults(), Set.of("sighmonk_tree_melee_skirmisher"), TokenType.SKILL, skirmisher),
                "a subclass-tagged player cannot see the subclass");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void dragonTokenOnlyReachesTheDragonTrees(GameTestHelper helper) {
        helper.assertTrue(TokenCategories.isEligible(TokenConfig.defaults(), Set.of(), TokenType.DRAGON, id("dragon")),
                "a dragon token cannot reach Draconic Legacy");
        helper.assertTrue(!TokenCategories.isEligible(TokenConfig.defaults(), Set.of(), TokenType.DRAGON, id("base")),
                "a dragon token reached the Adventurer tree");
        helper.assertTrue(
                !TokenCategories.isEligible(TokenConfig.defaults(), Set.of("sighmonk_class_melee"), TokenType.DRAGON, id("melee")),
                "a dragon token reached a class tree");
        helper.assertTrue(
                !TokenCategories.isEligible(TokenConfig.defaults(), Set.of("sighmonk_tree_melee_skirmisher"), TokenType.DRAGON,
                        id("melee_skirmisher")),
                "a dragon token reached a subclass tree");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void skillTokenCannotReachTheDragonTree(GameTestHelper helper) {
        helper.assertTrue(!TokenCategories.isEligible(TokenConfig.defaults(), Set.of(), TokenType.SKILL, id("dragon")),
                "a skill token reached Draconic Legacy");
        helper.assertTrue(!TokenCategories.isEligible(TokenConfig.defaults(), Set.of("sighmonk_class_melee"), TokenType.SKILL, id("dragon")),
                "a class-tagged skill token reached Draconic Legacy");
        helper.assertTrue(TokenCategories.isEligible(TokenConfig.defaults(), Set.of(), TokenType.SKILL, id("base")),
                "hiding Draconic Legacy took the Adventurer tree with it");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void dragonTokenConvertsIntoASkillToken(GameTestHelper helper) {
        RecipeHolder<?> holder = helper.getLevel().getRecipeManager()
                .byKey(ResourceLocation.fromNamespaceAndPath(SighmonkTokens.MOD_ID,
                        "dragon_token_to_skill_token"))
                .orElse(null);
        helper.assertTrue(holder != null, "the dragon token conversion recipe is missing");
        helper.assertTrue(holder.value() instanceof ShapelessRecipe,
                "the dragon token conversion is not shapeless");
        ShapelessRecipe recipe = (ShapelessRecipe) holder.value();
        helper.assertTrue(recipe.getIngredients().size() == 1,
                "the conversion does not take exactly one ingredient");
        helper.assertTrue(recipe.getIngredients().get(0).test(new ItemStack(ModItems.DRAGON_TOKEN.get())),
                "the conversion does not take a dragon token");
        helper.assertTrue(
                recipe.getResultItem(helper.getLevel().registryAccess()).is(ModItems.SKILL_TOKEN.get()),
                "the conversion does not produce a skill token");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void rowsShowHeldOfCap(GameTestHelper helper) {
        CategoryRow row = new CategoryRow(id("melee"), 5, 4);
        helper.assertTrue(row.cap() == 9, "cap is not held plus room");
        helper.assertTrue(!row.isFull(), "a row with room is reported full");
        helper.assertTrue(new CategoryRow(id("melee"), 0, 0).isFull(), "a row without room is not full");
        helper.assertTrue(new CategoryRow(id("melee"), 3, -1).cap() == -1,
                "an unknown limit does not report -1");
        helper.succeed();
    }

    private static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath("puffish_skills", path);
    }

    private TokenGameTests() {
    }
}
