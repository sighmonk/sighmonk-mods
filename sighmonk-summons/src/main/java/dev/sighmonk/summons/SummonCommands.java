package dev.sighmonk.summons;

import com.mojang.brigadier.arguments.DoubleArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import java.util.List;
import java.util.Locale;
import java.util.function.Function;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Mob;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.ModConfigSpec;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import org.jetbrains.annotations.Nullable;

@EventBusSubscriber(modid = SighmonkSummons.MOD_ID)
public final class SummonCommands {
    private static final SuggestionProvider<CommandSourceStack> ORDER_SUGGESTIONS =
            (context, builder) -> SharedSuggestionProvider.suggest(SummonUnlocks.KNOWN_ORDERS, builder);

    @SubscribeEvent
    public static void register(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("summons")
                .requires(source -> source.getEntity() instanceof ServerPlayer)
                .then(Commands.literal("follow").executes(SummonCommands::follow))
                .then(Commands.literal("stay").executes(SummonCommands::stay))
                .then(Commands.literal("stop").executes(SummonCommands::stay))
                .then(Commands.literal("aggressive").executes(SummonCommands::aggressive))
                .then(Commands.literal("recall").executes(SummonCommands::recall))
                .then(Commands.literal("status").executes(SummonCommands::status))
                .then(Commands.literal("smart")
                        .executes(context -> smart(context, null))
                        .then(Commands.literal("on").executes(context -> smart(context, true)))
                        .then(Commands.literal("off").executes(context -> smart(context, false))))
                .then(Commands.literal("auto").executes(SummonCommands::auto))
                .then(Commands.literal("guard")
                        .executes(context -> guard(context, SummonConfig.GUARD_RADIUS.get()))
                        .then(Commands.argument("radius", DoubleArgumentType.doubleArg(1.0D, 16.0D))
                                .executes(context -> guard(context,
                                        DoubleArgumentType.getDouble(context, "radius")))))
                .then(Commands.literal("unlock")
                        .then(Commands.argument("order", StringArgumentType.word())
                                .suggests(ORDER_SUGGESTIONS)
                                .executes(SummonCommands::unlock)))
                .then(Commands.literal("lock")
                        .requires(source -> source.hasPermission(2))
                        .then(Commands.argument("order", StringArgumentType.word())
                                .suggests(ORDER_SUGGESTIONS)
                                .executes(SummonCommands::lock))));
    }

    private static int follow(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        return applyOrder(context, SummonConfig.ORDER_FOLLOW, SummonOrder.FOLLOW,
                mob -> SummonOrderData.follow().withRole(SummonOrderData.read(mob).role()),
                "Summons follow you.");
    }

    private static int stay(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        return applyOrder(context, SummonConfig.ORDER_STAY, SummonOrder.STAY,
                mob -> SummonOrderData.order(SummonOrder.STAY, mob.blockPosition(), 0.0D)
                        .withRole(SummonOrderData.read(mob).role()),
                "Summons stop and hold their position.");
    }

    private static int guard(CommandContext<CommandSourceStack> context, double radius) throws CommandSyntaxException {
        return applyOrder(context, SummonConfig.ORDER_GUARD, SummonOrder.GUARD,
                mob -> SummonOrderData.order(SummonOrder.GUARD, null, radius)
                        .withRole(SummonOrderData.read(mob).role()),
                String.format(Locale.ROOT, "Summons guard you at %.1f blocks.", radius));
    }

    private static int aggressive(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        return applyOrder(context, SummonConfig.ORDER_AGGRESSIVE, SummonOrder.AGGRESSIVE,
                mob -> SummonOrderData.order(SummonOrder.AGGRESSIVE, null, 0.0D)
                        .withRole(SummonOrderData.read(mob).role()),
                "Summons attack everything nearby.");
    }

    private static int applyOrder(CommandContext<CommandSourceStack> context, ModConfigSpec.BooleanValue flag,
            SummonOrder order, Function<Mob, SummonOrderData> factory, String message)
            throws CommandSyntaxException {
        CommandSourceStack source = context.getSource();
        if (!enabled(source, flag, order.id())) {
            return 0;
        }
        ServerPlayer player = source.getPlayerOrException();
        if (!access(source, player) || !requireUnlocked(source, player, order.id())) {
            return 0;
        }
        SummonSmartMode.setActive(player, false);
        List<Mob> summons = SummonOrderService.ownedSummons(player);
        if (summons.isEmpty()) {
            return fail(source, "You have no summons.");
        }
        int applied = SummonOrderService.apply(summons, factory);
        source.sendSuccess(() -> Component.literal(message), false);
        SummonStateService.send(player);
        return applied;
    }

    private static int smart(CommandContext<CommandSourceStack> context, @Nullable Boolean desired)
            throws CommandSyntaxException {
        CommandSourceStack source = context.getSource();
        ServerPlayer player = source.getPlayerOrException();
        if (!SummonSmartMode.isEnabled()) {
            return fail(source, "Smart mode is disabled in the config.");
        }
        if (!access(source, player)
                || !requireUnlocked(source, player, SummonSmartMode.ORDER_ID)) {
            return 0;
        }
        boolean active = desired != null ? desired : !SummonSmartMode.isActive(player);
        if (active && (!requireUnlocked(source, player, SummonOrder.GUARD.id())
                || !requireUnlocked(source, player, SummonOrder.AGGRESSIVE.id()))) {
            return 0;
        }
        SummonSmartMode.setActive(player, active);
        source.sendSuccess(() -> Component.literal(active
                ? "Smart mode on: defenders guard, attackers roam."
                : "Smart mode off."), false);
        SummonStateService.send(player);
        return 1;
    }

    private static int auto(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        CommandSourceStack source = context.getSource();
        ServerPlayer player = source.getPlayerOrException();
        if (!access(source, player)) {
            return 0;
        }
        if (!SummonAutoRoles.isEnabled()) {
            return fail(source, "Automatic roles are disabled in the config.");
        }
        List<Mob> summons = SummonOrderService.ownedSummons(player);
        if (summons.isEmpty()) {
            return fail(source, "You have no summons.");
        }
        int changed = 0;
        for (Mob mob : summons) {
            SummonAutoRoles.clearManual(mob);
            if (SummonAutoRoles.apply(mob)) {
                changed++;
            }
        }
        if (SummonSmartMode.isActive(player)) {
            SummonSmartMode.applyAll(player);
        }
        SummonRosterService.send(player);
        SummonStateService.send(player);
        int reassigned = changed;
        source.sendSuccess(() -> Component.literal("Reassigned " + reassigned + " summons automatically."), false);
        return changed;
    }

    private static int recall(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        CommandSourceStack source = context.getSource();
        if (!enabled(source, SummonConfig.ORDER_RECALL, SummonOrder.RECALL_ID)) {
            return 0;
        }
        ServerPlayer player = source.getPlayerOrException();
        if (!access(source, player) || !requireUnlocked(source, player, SummonOrder.RECALL_ID)) {
            return 0;
        }
        SummonOrderService.RecallResult result = SummonOrderService.recall(player);
        if (result.cooldownTicksRemaining() > 0) {
            long seconds = (result.cooldownTicksRemaining() + 19L) / 20L;
            return fail(source, "Recall is on cooldown for " + seconds + "s.");
        }
        if (result.recalled() == 0) {
            return fail(source, "You have no summons.");
        }
        source.sendSuccess(() -> Component.literal("Recalled " + result.recalled() + " summons."), false);
        SummonStateService.send(player);
        return result.recalled();
    }

    private static int unlock(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        CommandSourceStack source = context.getSource();
        ServerPlayer player = source.getPlayerOrException();
        String order = orderArgument(context);
        if (order == null) {
            return fail(source, "Unknown order. Use one of " + String.join(", ", SummonUnlocks.KNOWN_ORDERS) + ".");
        }
        if (!SummonUnlocks.isGated(order)) {
            return fail(source, "The " + order + " order is not gated in the config.");
        }
        if (!SummonUnlocks.unlock(player, order)) {
            return fail(source, "The " + order + " order is already unlocked.");
        }
        source.sendSuccess(() -> Component.literal("Unlocked the " + order + " order."), false);
        SummonStateService.send(player);
        return 1;
    }

    private static int lock(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        CommandSourceStack source = context.getSource();
        ServerPlayer player = source.getPlayerOrException();
        String order = orderArgument(context);
        if (order == null) {
            return fail(source, "Unknown order. Use one of " + String.join(", ", SummonUnlocks.KNOWN_ORDERS) + ".");
        }
        if (!SummonUnlocks.lock(player, order)) {
            return fail(source, "The " + order + " order is not unlocked.");
        }
        source.sendSuccess(() -> Component.literal("Locked the " + order + " order."), false);
        SummonStateService.send(player);
        return 1;
    }

    private static int status(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        CommandSourceStack source = context.getSource();
        ServerPlayer player = source.getPlayerOrException();
        List<Mob> summons = SummonOrderService.ownedSummons(player);
        if (summons.isEmpty()) {
            return fail(source, "You have no summons.");
        }
        source.sendSuccess(() -> Component.literal("Summons:"), false);
        for (Mob mob : summons.stream().limit(12).toList()) {
            SummonOrderData data = SummonOrderData.read(mob);
            StringBuilder line = new StringBuilder(" - ")
                    .append(mob.getDisplayName().getString())
                    .append(": ")
                    .append(Component.translatable("screen.sighmonk_summons." + data.order().id()).getString())
                    .append(" (")
                    .append(data.role().id())
                    .append(')');
            if (data.anchor() != null) {
                line.append(" @ ")
                        .append(data.anchor().getX()).append(' ')
                        .append(data.anchor().getY()).append(' ')
                        .append(data.anchor().getZ());
            }
            String message = line.toString();
            source.sendSuccess(() -> Component.literal(message), false);
        }
        if (SummonSmartMode.isActive(player)) {
            source.sendSuccess(() -> Component.literal("Smart mode is active."), false);
        }
        return summons.size();
    }

    private static @Nullable String orderArgument(CommandContext<CommandSourceStack> context) {
        String value = StringArgumentType.getString(context, "order").toLowerCase(Locale.ROOT);
        return SummonUnlocks.KNOWN_ORDERS.contains(value) ? value : null;
    }

    private static boolean access(CommandSourceStack source, ServerPlayer player) {
        if (ControlItemCheck.canControl(player)) {
            return true;
        }
        source.sendFailure(Component.literal("You need a control bracelet to command summons."));
        return false;
    }

    private static boolean requireUnlocked(CommandSourceStack source, ServerPlayer player, String order) {
        if (SummonUnlocks.isUnlocked(player, order)) {
            return true;
        }
        source.sendFailure(Component.literal("The " + order + " order is locked. Unlock it first."));
        return false;
    }

    private static boolean enabled(CommandSourceStack source, ModConfigSpec.BooleanValue flag, String name) {
        if (flag.get()) {
            return true;
        }
        source.sendFailure(Component.literal("The " + name + " order is disabled in the config."));
        return false;
    }

    private static int fail(CommandSourceStack source, String message) {
        source.sendFailure(Component.literal(message));
        return 0;
    }

    private SummonCommands() {
    }
}
