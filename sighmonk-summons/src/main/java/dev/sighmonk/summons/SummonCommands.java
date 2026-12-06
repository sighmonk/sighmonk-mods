package dev.sighmonk.summons;

import com.mojang.brigadier.arguments.DoubleArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import java.util.List;
import java.util.Locale;
import java.util.function.Function;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.commands.arguments.coordinates.BlockPosArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.ModConfigSpec;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import org.jetbrains.annotations.Nullable;

@EventBusSubscriber(modid = SighmonkSummons.MOD_ID)
public final class SummonCommands {
    @SubscribeEvent
    public static void register(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("summons")
                .requires(source -> source.getEntity() instanceof ServerPlayer)
                .then(Commands.literal("follow").executes(SummonCommands::follow))
                .then(Commands.literal("stay").executes(SummonCommands::stay))
                .then(Commands.literal("passive").executes(SummonCommands::passive))
                .then(Commands.literal("recall").executes(SummonCommands::recall))
                .then(Commands.literal("status").executes(SummonCommands::status))
                .then(Commands.literal("attack")
                        .executes(context -> attack(context, null))
                        .then(Commands.argument("target", EntityArgument.entity())
                                .executes(context -> attack(context,
                                        EntityArgument.getEntity(context, "target")))))
                .then(Commands.literal("goto")
                        .executes(context -> gotoPosition(context, null))
                        .then(Commands.argument("pos", BlockPosArgument.blockPos())
                                .executes(context -> gotoPosition(context,
                                        BlockPosArgument.getBlockPos(context, "pos")))))
                .then(Commands.literal("guard")
                        .executes(context -> guard(context, SummonConfig.GUARD_RADIUS.get()))
                        .then(Commands.argument("radius", DoubleArgumentType.doubleArg(2.0D, 32.0D))
                                .executes(context -> guard(context,
                                        DoubleArgumentType.getDouble(context, "radius"))))));
    }

    private static int follow(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        if (!enabled(context.getSource(), SummonConfig.ORDER_FOLLOW, "follow")) {
            return 0;
        }
        return applyAll(context.getSource(), mob -> SummonOrderData.follow(), "Summons follow you.");
    }

    private static int stay(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        if (!enabled(context.getSource(), SummonConfig.ORDER_STAY, "stay")) {
            return 0;
        }
        return applyAll(context.getSource(),
                mob -> SummonOrderData.order(SummonOrder.STAY, mob.blockPosition(), 0.0D),
                "Summons hold their position.");
    }

    private static int passive(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        if (!enabled(context.getSource(), SummonConfig.ORDER_PASSIVE, "passive")) {
            return 0;
        }
        return applyAll(context.getSource(),
                mob -> SummonOrderData.order(SummonOrder.PASSIVE, null, 0.0D),
                "Summons only defend you.");
    }

    private static int guard(CommandContext<CommandSourceStack> context, double radius) throws CommandSyntaxException {
        if (!enabled(context.getSource(), SummonConfig.ORDER_GUARD, "guard")) {
            return 0;
        }
        return applyAll(context.getSource(),
                mob -> SummonOrderData.order(SummonOrder.GUARD, null, radius),
                String.format(Locale.ROOT, "Summons guard you at %.1f blocks.", radius));
    }

    private static int attack(CommandContext<CommandSourceStack> context, @Nullable Entity explicit)
            throws CommandSyntaxException {
        CommandSourceStack source = context.getSource();
        if (!enabled(source, SummonConfig.ORDER_ATTACK, "attack")) {
            return 0;
        }
        ServerPlayer player = source.getPlayerOrException();
        double reach = SummonConfig.COMMAND_REACH.get();
        LivingEntity target;
        if (explicit == null) {
            target = SummonOrderService.pickCommandTarget(player, reach);
        } else if (explicit instanceof LivingEntity living) {
            target = living;
        } else {
            return fail(source, "Target must be a living entity.");
        }

        if (target == null) {
            return fail(source, "No target under the crosshair and no recent target.");
        }
        if (target == player) {
            return fail(source, "You cannot order a summon to attack you.");
        }
        if (target.level() != player.level() || player.distanceToSqr(target) > reach * reach) {
            return fail(source, String.format(Locale.ROOT, "Target is out of command range (%.0f blocks).", reach));
        }
        if (SummonOrderService.isOwnedBy(target, player)) {
            return fail(source, "That is your own summon.");
        }
        if (SummonConfig.ATTACK_REQUIRES_LINE_OF_SIGHT.get() && !player.hasLineOfSight(target)) {
            return fail(source, "You need line of sight to the target.");
        }

        List<Mob> summons = owned(player);
        if (summons.isEmpty()) {
            return fail(source, "You have no summons.");
        }
        int applied = SummonOrderService.apply(summons, mob -> SummonOrderData.read(mob).asAttack(target.getUUID()));
        source.sendSuccess(() -> Component.literal("Summons attack " + target.getDisplayName().getString() + "."), false);
        return applied;
    }

    private static int gotoPosition(CommandContext<CommandSourceStack> context, @Nullable BlockPos explicit)
            throws CommandSyntaxException {
        CommandSourceStack source = context.getSource();
        if (!enabled(source, SummonConfig.ORDER_GOTO, "goto")) {
            return 0;
        }
        ServerPlayer player = source.getPlayerOrException();
        double reach = SummonConfig.COMMAND_REACH.get();
        BlockPos pos = explicit;
        if (pos == null) {
            HitResult hit = player.pick(reach, 0.0F, false);
            if (!(hit instanceof BlockHitResult blockHit) || blockHit.getType() != HitResult.Type.BLOCK) {
                return fail(source, "Look at a block within range or pass coordinates.");
            }
            pos = blockHit.getBlockPos();
        }
        if (!player.serverLevel().isLoaded(pos)) {
            return fail(source, "That position is not loaded.");
        }
        if (player.distanceToSqr(Vec3.atCenterOf(pos)) > reach * reach) {
            return fail(source, String.format(Locale.ROOT, "Position is out of command range (%.0f blocks).", reach));
        }
        BlockPos destination = pos;
        return applyAll(source,
                mob -> SummonOrderData.order(SummonOrder.GOTO, destination, 0.0D),
                String.format(Locale.ROOT, "Summons move to %d, %d, %d.",
                        destination.getX(), destination.getY(), destination.getZ()));
    }

    private static int recall(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        CommandSourceStack source = context.getSource();
        if (!enabled(source, SummonConfig.ORDER_RECALL, "recall")) {
            return 0;
        }
        SummonOrderService.RecallResult result = SummonOrderService.recall(source.getPlayerOrException());
        if (result.cooldownTicksRemaining() > 0) {
            long seconds = (result.cooldownTicksRemaining() + 19L) / 20L;
            return fail(source, "Recall is on cooldown for " + seconds + "s.");
        }
        if (result.recalled() == 0) {
            return fail(source, "You have no summons.");
        }
        source.sendSuccess(() -> Component.literal("Recalled " + result.recalled() + " summons."), false);
        return result.recalled();
    }

    private static int status(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        CommandSourceStack source = context.getSource();
        ServerPlayer player = source.getPlayerOrException();
        List<Mob> summons = owned(player);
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
            if (data.target() != null) {
                LivingEntity target = SummonOrderService.resolveTarget(mob, data.target());
                if (target != null) {
                    line.append(" -> ").append(target.getDisplayName().getString());
                }
            }
            String message = line.toString();
            source.sendSuccess(() -> Component.literal(message), false);
        }
        return summons.size();
    }

    private static int applyAll(CommandSourceStack source, Function<Mob, SummonOrderData> factory, String message)
            throws CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        List<Mob> summons = owned(player);
        if (summons.isEmpty()) {
            return fail(source, "You have no summons.");
        }
        int applied = SummonOrderService.apply(summons, factory);
        source.sendSuccess(() -> Component.literal(message), false);
        return applied;
    }

    private static List<Mob> owned(ServerPlayer player) {
        return SummonOrderService.ownedSummons(player);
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
