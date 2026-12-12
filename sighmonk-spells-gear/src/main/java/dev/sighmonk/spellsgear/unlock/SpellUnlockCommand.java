package dev.sighmonk.spellsgear.unlock;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.SimpleCommandExceptionType;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import dev.sighmonk.spellsgear.SighmonkSpellsGear;
import dev.sighmonk.spellsgear.SighmonkSpellsConfig;
import io.redspace.ironsspellbooks.api.registry.SpellRegistry;
import io.redspace.ironsspellbooks.api.spells.AbstractSpell;
import java.util.List;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.commands.arguments.ResourceLocationArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

/** {@code /sighmonk-spells-gear unlocks list|grant|revoke} for debugging and migrations. */
@EventBusSubscriber(modid = SighmonkSpellsGear.MOD_ID)
public final class SpellUnlockCommand {
    private static final String PLAYER = "player";
    private static final String SPELL = "spell";
    private static final SimpleCommandExceptionType UNKNOWN_SPELL =
            new SimpleCommandExceptionType(Component.literal("Unknown Iron's Spells spell"));

    private static final SuggestionProvider<CommandSourceStack> SPELL_SUGGESTIONS = (context, builder) ->
            SharedSuggestionProvider.suggestResource(
                    SpellRegistry.getEnabledSpells().stream().map(AbstractSpell::getSpellResource), builder);

    @SubscribeEvent
    public static void register(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("sighmonk-spells-gear")
                .then(Commands.literal("unlocks")
                        .requires(source -> source.hasPermission(2))
                        .then(Commands.literal("list")
                                .executes(context -> list(context.getSource(),
                                        context.getSource().getPlayerOrException()))
                                .then(Commands.argument(PLAYER, EntityArgument.player())
                                        .executes(context -> list(context.getSource(),
                                                EntityArgument.getPlayer(context, PLAYER)))))
                        .then(setCommand("grant", true))
                        .then(setCommand("revoke", false))));
    }

    private static LiteralArgumentBuilder<CommandSourceStack> setCommand(String name, boolean learned) {
        return Commands.literal(name)
                .then(Commands.argument(PLAYER, EntityArgument.player())
                        .then(Commands.argument(SPELL, ResourceLocationArgument.id())
                                .suggests(SPELL_SUGGESTIONS)
                                .executes(context -> set(context.getSource(),
                                        EntityArgument.getPlayer(context, PLAYER),
                                        ResourceLocationArgument.getId(context, SPELL), learned))));
    }

    private static int set(CommandSourceStack source, ServerPlayer player, ResourceLocation id, boolean learned)
            throws CommandSyntaxException {
        if (SpellRegistry.REGISTRY == null) {
            throw UNKNOWN_SPELL.create();
        }
        AbstractSpell spell = SpellRegistry.getSpell(id);
        if (spell == SpellRegistry.none()) {
            throw UNKNOWN_SPELL.create();
        }
        if (learned) {
            SpellUnlocks.learn(player, spell);
        } else {
            SpellUnlocks.forget(player, id);
        }
        source.sendSuccess(() -> Component.literal((learned ? "Unlocked " : "Revoked ") + id
                + (learned ? " for " : " from ") + player.getScoreboardName()), true);
        return 1;
    }

    private static int list(CommandSourceStack source, ServerPlayer player) {
        if (!SighmonkSpellsConfig.SPEC.isLoaded()) {
            source.sendFailure(Component.literal("The common config is not loaded yet"));
            return 0;
        }
        List<? extends String> gated = SighmonkSpellsConfig.GATED_SPELLS.get();
        if (gated.isEmpty()) {
            source.sendSuccess(() -> Component.literal("No gated spells are configured"), false);
            return 0;
        }
        for (String raw : gated) {
            ResourceLocation id = ResourceLocation.tryParse(raw);
            boolean learned = id != null && SpellRegistry.REGISTRY != null
                    && SpellRegistry.getSpell(id) != SpellRegistry.none()
                    && SpellRegistry.getSpell(id).isLearned(player);
            source.sendSuccess(() -> Component.literal(raw + ": " + (learned ? "unlocked" : "locked")), false);
        }
        return gated.size();
    }

    private SpellUnlockCommand() {
    }
}
