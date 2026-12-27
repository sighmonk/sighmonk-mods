package dev.sighmonk.core;

import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import java.io.IOException;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.loading.FMLPaths;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import org.jetbrains.annotations.Nullable;

@EventBusSubscriber(modid = SighmonkCore.MOD_ID)
public final class SighmonkCommands {
    private static final String PUFFISH_MOD_ID = "puffish_skills";
    private static final String CURIOS_MOD_ID = "curios";
    private static final String FIW_BOSSES_MOD_ID = "fiw_bosses";
    private static final String HERACLES_MOD_ID = "heracles";

    private static final SuggestionProvider<CommandSourceStack> SLOT_SUGGESTIONS =
            (context, builder) -> SharedSuggestionProvider.suggest(knownSlots(context.getSource()), builder);

    @SubscribeEvent
    public static void register(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("sighmonk")
                .requires(source -> source.hasPermission(2))
                .then(Commands.literal("selfcheck")
                        .executes(SighmonkCommands::selfcheck))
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

    private static int selfcheck(CommandContext<CommandSourceStack> context) {
        String report = selfcheckReport();
        boolean ok = report.endsWith("result=ok");
        context.getSource().sendSuccess(() -> Component.literal(report), false);
        return ok ? 1 : 0;
    }

    /**
     * One line for RCON assertions: mod version, loaded Pufferfish category ids and the state of
     * the pack's Fiw Bosses and Heracles data directories. Missing pack data is a state, not an
     * error, so the command is useful in an isolated dev server too.
     */
    static String selfcheckReport() {
        String version = ModList.get().getModContainerById(SighmonkCore.MOD_ID)
                .map(container -> container.getModInfo().getVersion().toString())
                .orElse("unknown");
        List<String> skillIds = List.of();
        if (loaded(PUFFISH_MOD_ID)) {
            try {
                skillIds = SkillsReset.loadedIds();
            } catch (RuntimeException exception) {
                SighmonkCore.LOGGER.warn("Sighmonk selfcheck could not list Pufferfish categories", exception);
            }
        }
        Path configDir = FMLPaths.CONFIGDIR.get();
        DataState bosses = inspectData(configDir.resolve("fiw_bosses").resolve("bosses"), true);
        DataState quests = inspectData(configDir.resolve("heracles").resolve("quests"), false);
        boolean ok = !version.equals("unknown") && bosses.ok() && quests.ok();
        return new StringBuilder("sighmonk selfcheck")
                .append(" version=").append(version)
                .append(" skills=").append(skillIds.size())
                .append(" skill_ids=").append(skillIds.isEmpty() ? "none" : String.join(",", skillIds))
                .append(" puffish_skills=").append(loaded(PUFFISH_MOD_ID) ? "loaded" : "missing")
                .append(" bosses=").append(bosses.label())
                .append(" fiw_bosses=").append(loaded(FIW_BOSSES_MOD_ID) ? "loaded" : "missing")
                .append(" quests=").append(quests.label())
                .append(" heracles=").append(loaded(HERACLES_MOD_ID) ? "loaded" : "missing")
                .append(" result=").append(ok ? "ok" : "invalid")
                .toString();
    }

    private static DataState inspectData(Path root, boolean requireId) {
        if (!Files.isDirectory(root)) {
            return new DataState("missing", true);
        }
        List<Path> files;
        try (Stream<Path> stream = Files.walk(root)) {
            files = stream.filter(Files::isRegularFile)
                    .filter(path -> path.getFileName().toString().endsWith(".json"))
                    .sorted()
                    .toList();
        } catch (IOException exception) {
            return new DataState("unreadable", false);
        }
        if (files.isEmpty()) {
            return new DataState("empty(0)", true);
        }
        int invalid = 0;
        for (Path file : files) {
            try (Reader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
                JsonElement element = JsonParser.parseReader(reader);
                if (!element.isJsonObject()) {
                    invalid++;
                    continue;
                }
                if (requireId) {
                    JsonElement id = element.getAsJsonObject().get("id");
                    if (id == null || !id.isJsonPrimitive() || !id.getAsJsonPrimitive().isString()) {
                        invalid++;
                    }
                }
            } catch (IOException | RuntimeException exception) {
                invalid++;
            }
        }
        if (invalid > 0) {
            return new DataState("invalid(" + invalid + "/" + files.size() + ")", false);
        }
        return new DataState("ok(" + files.size() + ")", true);
    }

    private record DataState(String label, boolean ok) {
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
