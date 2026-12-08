package dev.sighmonk.core;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.tree.CommandNode;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(SighmonkCore.MOD_ID)
@PrefixGameTestTemplate(false)
@EventBusSubscriber(modid = SighmonkCore.MOD_ID)
public final class SighmonkGameTests {
    private static final String ROOT = "sighmonk";

    @SubscribeEvent
    public static void register(RegisterGameTestsEvent event) {
        event.register(SighmonkGameTests.class);
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void commandsRequireOperator(GameTestHelper helper) {
        CommandDispatcher<CommandSourceStack> dispatcher =
                helper.getLevel().getServer().getCommands().getDispatcher();
        CommandNode<CommandSourceStack> root = dispatcher.getRoot().getChild(ROOT);
        helper.assertTrue(root != null, "the /sighmonk tree is not registered");

        CommandSourceStack operator = helper.getLevel().getServer().createCommandSourceStack();
        helper.assertTrue(root.getRequirement().test(operator), "the operator source fails the /sighmonk requirement");
        helper.assertTrue(!root.getRequirement().test(operator.withPermission(1)),
                "permission level 1 passes the /sighmonk requirement");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void slotNamesNormalize(GameTestHelper helper) {
        helper.assertTrue("charm".equals(CuriosSlots.normalizeSlot("curios:Charm")), "namespace prefix not stripped");
        helper.assertTrue("charm".equals(CuriosSlots.normalizeSlot("CHARM")), "slot name not lowercased");
        helper.succeed();
    }

    private SighmonkGameTests() {
    }
}
