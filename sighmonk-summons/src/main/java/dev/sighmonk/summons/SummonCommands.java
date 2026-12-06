package dev.sighmonk.summons;

import com.mojang.brigadier.arguments.DoubleArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import java.util.List;
import java.util.Locale;
import java.util.function.Function;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Mob;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.ModConfigSpec;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

@EventBusSubscriber(modid = SighmonkSummons.MOD_ID)
public final class SummonCommands {
    @SubscribeEvent
    public static void register(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("summons")
                .requires(source -> source.getEntity() instanceof ServerPlayer)
                .then(Commands.literal("follow").executes(SummonCommands::follow))
                .then(Commands.literal("stay").executes(SummonCommands::stay))
                .then(Commands.literal("aggressive").executes(SummonCommands::aggressive))
                .then(Commands.literal("recall").executes(SummonCommands::recall))
                .then(Commands.literal("status").executes(SummonCommands::status))
                .then(Commands.literal("guard")
                        .executes(context -> guard(context, SummonConfig.GUARD_RADIUS.get()))
                        .then(Commands.argument("radius", DoubleArgumentType.doubleArg(1.0D, 16.0D))
                                .executes(context -> guard(context,
                                        DoubleArgumentType.getDouble(context, "radius"))))));
    }

    private static int follow(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        if (!enabled(context.getSource(), SummonConfig.ORDER_FOLLOW, "follow")) {
            return 0;
        }
        return applyAll(context.getSource(),
                mob -> SummonOrderData.follow().withRole(SummonOrderData.read(mob).role()),
                "Summons follow you.");
    }

    private static int stay(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        if (!enabled(context.getSource(), SummonConfig.ORDER_STAY, "stay")) {
            return 0;
        }
        return applyAll(context.getSource(),
                mob -> SummonOrderData.order(SummonOrder.STAY, mob.blockPosition(), 0.0D)
                        .withRole(SummonOrderData.read(mob).role()),
                "Summons hold their position.");
    }

    private static int guard(CommandContext<CommandSourceStack> context, double radius) throws CommandSyntaxException {
        if (!enabled(context.getSource(), SummonConfig.ORDER_GUARD, "guard")) {
            return 0;
        }
        return applyAll(context.getSource(),
                mob -> SummonOrderData.order(SummonOrder.GUARD, null, radius)
                        .withRole(SummonOrderData.read(mob).role()),
                String.format(Locale.ROOT, "Summons guard you at %.1f blocks.", radius));
    }

    private static int aggressive(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        if (!enabled(context.getSource(), SummonConfig.ORDER_AGGRESSIVE, "aggressive")) {
            return 0;
        }
        return applyAll(context.getSource(),
                mob -> SummonOrderData.order(SummonOrder.AGGRESSIVE, null, 0.0D)
                        .withRole(SummonOrderData.read(mob).role()),
                "Summons attack everything nearby.");
    }

    private static int recall(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        CommandSourceStack source = context.getSource();
        if (!enabled(source, SummonConfig.ORDER_RECALL, "recall")) {
            return 0;
        }
        ServerPlayer player = source.getPlayerOrException();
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
                    .append(data.order().id());
            if (data.anchor() != null) {
                line.append(" @ ")
                        .append(data.anchor().getX()).append(' ')
                        .append(data.anchor().getY()).append(' ')
                        .append(data.anchor().getZ());
            }
            String message = line.toString();
            source.sendSuccess(() -> Component.literal(message), false);
        }
        return summons.size();
    }

    private static int applyAll(CommandSourceStack source, Function<Mob, SummonOrderData> factory, String message)
            throws CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        List<Mob> summons = SummonOrderService.ownedSummons(player);
        if (summons.isEmpty()) {
            return fail(source, "You have no summons.");
        }
        int applied = SummonOrderService.apply(summons, factory);
        source.sendSuccess(() -> Component.literal(message), false);
        SummonStateService.send(player);
        return applied;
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
