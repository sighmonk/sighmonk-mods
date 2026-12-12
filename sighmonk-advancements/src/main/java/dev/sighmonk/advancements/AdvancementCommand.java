package dev.sighmonk.advancements;

import com.mojang.brigadier.arguments.StringArgumentType;
import net.minecraft.commands.Commands;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

/**
 * The click action arrives here only when the client did not intercept it, for example a vanilla
 * client on a server that has the mod. Nothing to do: the action is a client-side screen change.
 */
public final class AdvancementCommand {
    private AdvancementCommand() {
    }

    public static void register(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal(SighmonkAdvancements.MOD_ID)
                .then(Commands.literal("open")
                        .then(Commands.argument("advancement", StringArgumentType.greedyString())
                                .executes(context -> 0))));
    }
}
