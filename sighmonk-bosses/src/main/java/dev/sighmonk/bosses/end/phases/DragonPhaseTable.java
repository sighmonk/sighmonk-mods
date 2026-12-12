package dev.sighmonk.bosses.end.phases;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.logging.LogUtils;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.neoforged.fml.loading.FMLPaths;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;

/**
 * The phase and attack tables of the reborn dragon. A pack can override the shipped table with
 * {@code config/sighmonk_bosses/dragon_phases.json}; the bundled copy is used otherwise.
 */
public final class DragonPhaseTable {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final String CONFIG_FILE = "sighmonk_bosses/dragon_phases.json";
    private static final String BUNDLED_RESOURCE = "/data/sighmonk_bosses/dragon_phases.json";
    private static final Object LOCK = new Object();

    @Nullable
    private static volatile DragonPhaseTable loaded;

    private final List<DragonPhaseSpec> phases;
    private final int perchY;
    private final double arenaRadius;
    private final double arenaMinY;
    private final double arenaMaxY;
    private final String source;

    private DragonPhaseTable(List<DragonPhaseSpec> phases, int perchY, double arenaRadius, double arenaMinY,
            double arenaMaxY, String source) {
        this.phases = List.copyOf(phases);
        this.perchY = perchY;
        this.arenaRadius = arenaRadius;
        this.arenaMinY = arenaMinY;
        this.arenaMaxY = arenaMaxY;
        this.source = source;
    }

    /** Loads the table once. Returns {@code null} when neither the override nor the bundled file parses. */
    @Nullable
    public static DragonPhaseTable get() {
        DragonPhaseTable table = loaded;
        if (table != null) {
            return table;
        }
        synchronized (LOCK) {
            if (loaded == null) {
                loaded = load();
            }
            return loaded;
        }
    }

    public static void invalidate() {
        synchronized (LOCK) {
            loaded = null;
        }
    }
    @Nullable
    private static DragonPhaseTable load() {
        Path override = FMLPaths.CONFIGDIR.get().resolve(CONFIG_FILE);
        if (Files.isRegularFile(override)) {
            try {
                DragonPhaseTable table = parse(Files.readString(override, StandardCharsets.UTF_8), override.toString());
                LOGGER.info("Dragon phases: loaded {} from {}", table.describe(), override);
                return table;
            } catch (IOException | RuntimeException exception) {
                LOGGER.error("Dragon phases: {} could not be read, falling back to the bundled table",
                        override, exception);
            }
        }

        try (InputStream stream = DragonPhaseTable.class.getResourceAsStream(BUNDLED_RESOURCE)) {
            if (stream == null) {
                LOGGER.error("Dragon phases: the bundled table {} is missing", BUNDLED_RESOURCE);
                return null;
            }
            DragonPhaseTable table = parse(new String(stream.readAllBytes(), StandardCharsets.UTF_8),
                    BUNDLED_RESOURCE);
            LOGGER.info("Dragon phases: loaded {} from the mod jar", table.describe());
            return table;
        } catch (IOException | RuntimeException exception) {
            LOGGER.error("Dragon phases: the bundled table could not be parsed", exception);
            return null;
        }
    }

    static DragonPhaseTable parse(String json, String source) {
        JsonObject root = JsonParser.parseString(json).getAsJsonObject();
        JsonArray phaseArray = require(root, "phases").getAsJsonArray();
        List<DragonPhaseSpec> phases = new ArrayList<>(phaseArray.size());
        for (JsonElement element : phaseArray) {
            phases.add(parsePhase(element.getAsJsonObject()));
        }
        phases.sort(Comparator.comparingDouble(DragonPhaseSpec::startsAt).reversed());

        List<String> issues = new ArrayList<>();
        validate(phases, issues);
        for (String issue : issues) {
            LOGGER.warn("Dragon phases ({}): {}", source, issue);
        }

        JsonObject perch = root.has("perch") ? root.getAsJsonObject("perch") : new JsonObject();
        JsonObject arena = root.has("arena") ? root.getAsJsonObject("arena") : new JsonObject();
        return new DragonPhaseTable(
                phases,
                perch.has("y") ? perch.get("y").getAsInt() : 78,
                arena.has("radius") ? arena.get("radius").getAsDouble() : 72.0D,
                arena.has("minY") ? arena.get("minY").getAsDouble() : 52.0D,
                arena.has("maxY") ? arena.get("maxY").getAsDouble() : 132.0D,
                source);
    }

    private static DragonPhaseSpec parsePhase(JsonObject phase) {
        String id = require(phase, "id").getAsString();
        DragonAttackType.School lead = DragonAttackType.School.byId(
                phase.has("lead") ? phase.get("lead").getAsString() : "");
        if (lead == null) {
            throw new IllegalArgumentException("phase '" + id + "' has no valid lead class");
        }
        JsonObject stance = phase.has("stance") ? phase.getAsJsonObject("stance") : new JsonObject();
        List<DragonAttackSpec> attacks = new ArrayList<>();
        if (phase.has("attacks")) {
            for (JsonElement element : phase.getAsJsonArray("attacks")) {
                DragonAttackType type = DragonAttackType.byId(element.getAsJsonObject().get("type").getAsString());
                if (type == null) {
                    throw new IllegalArgumentException("phase '" + id + "' names an unknown attack type");
                }
                attacks.add(parseAttack(element.getAsJsonObject(), type));
            }
        }
        return new DragonPhaseSpec(
                id,
                phase.get("startsAt").getAsDouble(),
                lead,
                phase.has("name") ? phase.get("name").getAsString() : "message.sighmonk_bosses.phase." + id,
                phase.has("transitionMessage") ? phase.get("transitionMessage").getAsString() : "",
                stance.has("radius") ? stance.get("radius").getAsDouble() : 10.0D,
                stance.has("height") ? stance.get("height").getAsDouble() : 8.0D,
                stance.has("speed") ? stance.get("speed").getAsDouble() : 0.5D,
                attacks);
    }

    private static DragonAttackSpec parseAttack(JsonObject attack, DragonAttackType type) {
        return new DragonAttackSpec(
                require(attack, "id").getAsString(),
                type,
                attack.has("cooldownTicks") ? attack.get("cooldownTicks").getAsInt() : 200,
                attack.has("weight") ? Math.max(1, attack.get("weight").getAsInt()) : 1,
                attack.has("telegraphTicks") ? attack.get("telegraphTicks").getAsInt() : 20,
                attack.has("durationTicks") ? attack.get("durationTicks").getAsInt() : 0,
                attack.has("damage") ? attack.get("damage").getAsDouble() : 0.0D,
                attack.has("radius") ? attack.get("radius").getAsDouble() : 3.0D,
                attack.has("speed") ? attack.get("speed").getAsDouble() : 0.5D,
                attack.has("params") ? attack.getAsJsonObject("params") : new JsonObject());
    }

    private static JsonElement require(JsonObject object, String member) {
        if (!object.has(member)) {
            throw new IllegalArgumentException("missing '" + member + "'");
        }
        return object.get(member);
    }

    private static void validate(List<DragonPhaseSpec> phases, List<String> issues) {
        if (phases.size() < 2) {
            issues.add("fewer than two phases, the fight cannot change shape");
        }
        if (!phases.isEmpty() && Math.abs(phases.get(0).startsAt() - 1.0D) > 1.0E-4D) {
            issues.add("the first phase must start at full health (startsAt 1.0)");
        }
        for (int i = 1; i < phases.size(); i++) {
            if (phases.get(i).startsAt() >= phases.get(i - 1).startsAt()) {
                issues.add("phase '" + phases.get(i).id() + "' does not start below the phase before it");
            }
        }
        for (DragonPhaseSpec phase : phases) {
            if (phase.attacks().isEmpty()) {
                issues.add("phase '" + phase.id() + "' has no attacks");
            }
            for (DragonAttackType.School school : List.of(DragonAttackType.School.MELEE,
                    DragonAttackType.School.RANGER, DragonAttackType.School.MAGE,
                    DragonAttackType.School.SUMMONER)) {
                if (!phase.hasSchool(school)) {
                    issues.add("phase '" + phase.id() + "' draws nothing from the " + school + " class");
                }
            }
            for (DragonAttackSpec attack : phase.attacks()) {
                if (attack.telegraphTicks() < 5 && attack.damage() > 0.0D) {
                    issues.add("attack '" + attack.id() + "' deals damage without a real telegraph ("
                            + attack.telegraphTicks() + " ticks)");
                }
                if (attack.damage() < 0.0D) {
                    issues.add("attack '" + attack.id() + "' has negative damage");
                }
            }
        }
    }

    /** The phase for a health fraction, using {@code startsAt} as the top of each band. */
    public DragonPhaseSpec phaseFor(double healthFraction) {
        int index = 0;
        for (int i = 1; i < phases.size(); i++) {
            if (healthFraction < phases.get(i).startsAt()) {
                index = i;
            }
        }
        return phases.get(index);
    }

    public int indexOf(DragonPhaseSpec phase) {
        return phases.indexOf(phase);
    }

    public List<DragonPhaseSpec> phases() {
        return phases;
    }

    public int perchY() {
        return perchY;
    }

    public double arenaRadius() {
        return arenaRadius;
    }

    public double arenaMinY() {
        return arenaMinY;
    }

    public double arenaMaxY() {
        return arenaMaxY;
    }

    public String describe() {
        StringBuilder builder = new StringBuilder(phases.size() + " phases from " + source);
        for (DragonPhaseSpec phase : phases) {
            builder.append("; ").append(phase.id()).append(" at ").append(phase.startsAt())
                    .append(" (").append(phase.attacks().size()).append(" attacks)");
        }
        return builder.toString();
    }
}
