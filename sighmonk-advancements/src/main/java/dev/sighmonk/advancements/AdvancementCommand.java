package dev.sighmonk.advancements;

import com.mojang.brigadier.arguments.StringArgumentType;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

/**
 * The {@code open} branch exists only when the client did not intercept the click, for example a
 * vanilla client on a server that has the mod. Nothing to do there: it is a client-side screen
 * change.
 *
 * <p>{@code claim_cycle} is what the repeatable advancement quest calls on claim. It moves the
 * player's cycle baseline up by one block of 25 advancements and republishes, so the same quest can
 * be completed again only after 25 more advancements.
 */
public final class AdvancementCommand {
    private AdvancementCommand() {
    }

    public static void register(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal(SighmonkAdvancements.MOD_ID)
                .then(Commands.literal("open")
                        .then(Commands.argument("advancement", StringArgumentType.greedyString())
                                .executes(context -> 0)))
                .then(Commands.literal("claim_cycle")
                        .requires(source -> source.getEntity() instanceof ServerPlayer)
                        .executes(context -> {
                            ServerPlayer player = context.getSource().getPlayerOrException();
                            boolean claimed = AdvancementCounter.claimCycle(player);
                            context.getSource().sendSuccess(() -> Component.translatable(
                                    claimed
                                            ? "command.sighmonk_advancements.claimed"
                                            : "command.sighmonk_advancements.claim_nothing"), false);
                            return claimed ? 1 : 0;
                        })));
    }
}
