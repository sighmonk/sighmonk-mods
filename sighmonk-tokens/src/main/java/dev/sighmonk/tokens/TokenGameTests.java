package dev.sighmonk.tokens;

import java.util.Set;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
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
    public static void eligibilityFollowsTheRuleTable(GameTestHelper helper) {
        ResourceLocation base = id("base");
        ResourceLocation dragon = id("dragon");
        ResourceLocation melee = id("melee");
        ResourceLocation skirmisher = id("melee_skirmisher");

        helper.assertTrue(TokenCategories.isEligible(Set.of(), base), "base is not always listed");
        helper.assertTrue(!TokenCategories.isEligible(Set.of("sighmonk_class_melee"), dragon),
                "dragon is listed for a class-tagged player");
        helper.assertTrue(!TokenCategories.isEligible(Set.of(), melee), "an untagged class is listed");
        helper.assertTrue(TokenCategories.isEligible(Set.of("sighmonk_class_melee"), melee),
                "a class-tagged player cannot see the class");
        helper.assertTrue(TokenCategories.isEligible(Set.of("sighmonk_tree_melee_skirmisher"), skirmisher),
                "a subclass-tagged player cannot see the subclass");
        helper.succeed();
    }

    private static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath("puffish_skills", path);
    }

    private TokenGameTests() {
    }
}
