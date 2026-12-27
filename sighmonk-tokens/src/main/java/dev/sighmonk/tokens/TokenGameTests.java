package dev.sighmonk.tokens;

import com.mojang.authlib.GameProfile;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.FileTime;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ClientInformation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.ShapelessRecipe;
import net.minecraft.world.level.GameType;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.loading.FMLPaths;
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
    public static void tokenItemsAndMenuAreRegistered(GameTestHelper helper) {
        helper.assertTrue(BuiltInRegistries.ITEM.getKey(ModItems.SKILL_TOKEN.get()).toString()
                        .equals("sighmonk_tokens:skill_token"),
                "the skill token item is registered as " + BuiltInRegistries.ITEM.getKey(ModItems.SKILL_TOKEN.get()));
        helper.assertTrue(BuiltInRegistries.ITEM.getKey(ModItems.DRAGON_TOKEN.get()).toString()
                        .equals("sighmonk_tokens:dragon_token"),
                "the dragon token item is registered as " + BuiltInRegistries.ITEM.getKey(ModItems.DRAGON_TOKEN.get()));
        helper.assertTrue(BuiltInRegistries.MENU.getKey(ModMenus.SKILL_TOKEN.get()).toString()
                        .equals("sighmonk_tokens:skill_token"),
                "the token menu is registered as " + BuiltInRegistries.MENU.getKey(ModMenus.SKILL_TOKEN.get()));
        helper.assertTrue(SighmonkTokens.POINTS_SOURCE.toString().equals("sighmonk_tokens:skill_token"),
                "the points source changed to " + SighmonkTokens.POINTS_SOURCE);
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 40)
    public static void tokenTypeAndHeldCountFollowTheStack(GameTestHelper helper) {
        ItemStack skill = new ItemStack(ModItems.SKILL_TOKEN.get(), 5);
        ItemStack dragon = new ItemStack(ModItems.DRAGON_TOKEN.get(), 3);

        helper.assertTrue(TokenCategories.typeOf(skill) == TokenType.SKILL, "the skill token is not SKILL");
        helper.assertTrue(TokenCategories.typeOf(dragon) == TokenType.DRAGON, "the dragon token is not DRAGON");
        helper.assertTrue(TokenCategories.typeOf(new ItemStack(Items.STICK)) == null, "a stick is a token");

        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, skill);
        helper.assertTrue(TokenCategories.heldType(player, InteractionHand.MAIN_HAND) == TokenType.SKILL,
                "the held skill token was not recognised");
        helper.assertTrue(TokenCategories.heldTokens(player, InteractionHand.MAIN_HAND) == 5,
                "the held skill token count is not the stack size");

        player.setItemInHand(InteractionHand.MAIN_HAND, dragon);
        helper.assertTrue(TokenCategories.heldType(player, InteractionHand.MAIN_HAND) == TokenType.DRAGON,
                "the held dragon token was not recognised");
        helper.assertTrue(TokenCategories.heldTokens(player, InteractionHand.MAIN_HAND) == 3,
                "the held dragon token count is not the stack size");

        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.STICK));
        helper.assertTrue(TokenCategories.heldType(player, InteractionHand.MAIN_HAND) == null,
                "a stick is held as a token");
        helper.assertTrue(TokenCategories.heldTokens(player, InteractionHand.MAIN_HAND) == 0,
                "a stick has a token count");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 40)
    public static void allocateRefusesWrongTreeAndInvalidAmounts(GameTestHelper helper) {
        ServerPlayer player = new ServerPlayer(helper.getLevel().getServer(), helper.getLevel(),
                new GameProfile(UUID.randomUUID(), "test-mock-player"), ClientInformation.createDefault());
        ItemStack skill = new ItemStack(ModItems.SKILL_TOKEN.get(), 4);
        player.setItemInHand(InteractionHand.MAIN_HAND, skill);
        ResourceLocation base = id("base");
        ResourceLocation dragon = id("dragon");

        helper.assertTrue(TokenCategories.allocate(player, InteractionHand.MAIN_HAND, dragon, 1) == 0,
                "a skill token spent into the dragon tree");
        helper.assertTrue(TokenCategories.allocate(player, InteractionHand.MAIN_HAND, base, 0) == 0,
                "a zero allocation succeeded");
        helper.assertTrue(TokenCategories.allocate(player, InteractionHand.MAIN_HAND, base, -2) == 0,
                "a negative allocation succeeded");
        helper.assertTrue(TokenCategories.allocate(player, null, base, 1) == 0,
                "a null hand allocated");
        helper.assertTrue(skill.getCount() == 4, "a refused allocation consumed tokens");

        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.STICK, 2));
        helper.assertTrue(TokenCategories.allocate(player, InteractionHand.MAIN_HAND, base, 1) == 0,
                "a non-token allocated");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void limitsComeFromCategoryConfig(GameTestHelper helper) {
        Path category = FMLPaths.CONFIGDIR.get()
                .resolve("puffish_skills").resolve("categories").resolve("limit_probe").resolve("category.json");
        try {
            Files.createDirectories(category.getParent());
            Files.writeString(category, "{\"spent_points_limit\": 12}", StandardCharsets.UTF_8);
            Files.setLastModifiedTime(category, FileTime.fromMillis(System.currentTimeMillis() + 1000L));
            helper.assertTrue(TokenLimits.limit(id("limit_probe")) == 12,
                    "the category limit did not come from category.json");

            Files.writeString(category, "{\"spent_points_limit\": 20}", StandardCharsets.UTF_8);
            Files.setLastModifiedTime(category, FileTime.fromMillis(System.currentTimeMillis() + 2000L));
            helper.assertTrue(TokenLimits.limit(id("limit_probe")) == 20,
                    "a changed category limit was not re-read");
            helper.assertTrue(TokenLimits.limit(ResourceLocation.fromNamespaceAndPath("other", "limit_probe")) == -1,
                    "a non-puffish category reported a limit");
            helper.assertTrue(TokenLimits.limit(id("missing_probe")) == -1,
                    "a missing category reported a limit");
        } catch (IOException exception) {
            throw new AssertionError("could not write the category probe config", exception);
        } finally {
            try {
                Files.deleteIfExists(category);
                Files.deleteIfExists(category.getParent());
                Files.deleteIfExists(category.getParent().getParent());
            } catch (IOException ignored) {
                // Leave the ignored test directory behind if a file is still locked.
            }
        }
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
