package dev.sighmonk.core;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import java.util.List;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import org.jetbrains.annotations.Nullable;

@EventBusSubscriber(modid = SighmonkCore.MOD_ID)
public final class SighmonkCommands {
    private static final String PUFFISH_MOD_ID = "puffish_skills";
    private static final String CURIOS_MOD_ID = "curios";

    private static final SuggestionProvider<CommandSourceStack> SLOT_SUGGESTIONS =
            (context, builder) -> SharedSuggestionProvider.suggest(knownSlots(context.getSource()), builder);

    @SubscribeEvent
    public static void register(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("sighmonk")
                .requires(source -> source.hasPermission(2))
                .then(Commands.literal("resetTree")
                        .executes(context -> resetTree(context, null))
                        .then(Commands.argument("player", EntityArgument.player())
                                .executes(context -> resetTree(context,
                                        EntityArgument.getPlayer(context, "player")))))
                .then(Commands.literal("curios")
                        .then(Commands.literal("slot")
                                .then(Commands.argument("slot", StringArgumentType.word())
                                        .suggests(SLOT_SUGGESTIONS)
                                        .executes(context -> grantSlot(context, null, 1))
                                        .then(Commands.argument("player", EntityArgument.player())
                                                .executes(context -> grantSlot(context,
                                                        EntityArgument.getPlayer(context, "player"), 1))
                                                .then(Commands.argument("amount", IntegerArgumentType.integer())
                                                        .executes(context -> grantSlot(context,
                                                                EntityArgument.getPlayer(context, "player"),
                                                                IntegerArgumentType.getInteger(context, "amount")))))))));
    }

    private static int resetTree(CommandContext<CommandSourceStack> context, @Nullable ServerPlayer targetArg)
            throws CommandSyntaxException {
        CommandSourceStack source = context.getSource();
        if (!loaded(PUFFISH_MOD_ID)) {
            return fail(source, "Pufferfish's Skills is not installed.");
        }
        ServerPlayer target = player(context, targetArg);
        int categories = SkillsReset.resetAll(target);
        int modifiers = loaded(CURIOS_MOD_ID) ? CuriosSlots.removeTreeModifiers(target) : 0;
        String message = "Reset " + categories + " categories and removed " + modifiers
                + " tree slot modifiers for " + target.getGameProfile().getName() + ".";
        source.sendSuccess(() -> Component.literal(message), true);
        return categories;
    }

    private static int grantSlot(CommandContext<CommandSourceStack> context, @Nullable ServerPlayer targetArg,
            int amount) throws CommandSyntaxException {
        CommandSourceStack source = context.getSource();
        if (!loaded(CURIOS_MOD_ID)) {
            return fail(source, "Curios is not installed.");
        }
        if (amount == 0) {
            return fail(source, "Amount must not be zero.");
        }
        ServerPlayer target = player(context, targetArg);
        String slot = CuriosSlots.normalizeSlot(StringArgumentType.getString(context, "slot"));
        if (!CuriosSlots.isKnown(target, slot)) {
            List<String> known = CuriosSlots.knownSlots(target);
            return fail(source, "Unknown slot '" + slot + "'. Known slots: "
                    + (known.isEmpty() ? "none" : String.join(", ", known)) + ".");
        }
        CuriosSlots.grant(target, slot, amount);
        String message = (amount > 0 ? "Granted " : "Removed ") + Math.abs(amount) + " " + slot
                + " slot(s) for " + target.getGameProfile().getName() + ".";
        source.sendSuccess(() -> Component.literal(message), true);
        return amount;
    }

    private static ServerPlayer player(CommandContext<CommandSourceStack> context, @Nullable ServerPlayer target)
            throws CommandSyntaxException {
        return target != null ? target : context.getSource().getPlayerOrException();
    }

    private static List<String> knownSlots(CommandSourceStack source) {
        ServerPlayer player = source.getPlayer();
        if (player == null || !loaded(CURIOS_MOD_ID)) {
            return List.of();
        }
        return CuriosSlots.knownSlots(player);
    }

    private static boolean loaded(String modId) {
        return ModList.get().isLoaded(modId);
    }

    private static int fail(CommandSourceStack source, String message) {
        source.sendFailure(Component.literal(message));
        return 0;
    }

    private SighmonkCommands() {
    }
}
