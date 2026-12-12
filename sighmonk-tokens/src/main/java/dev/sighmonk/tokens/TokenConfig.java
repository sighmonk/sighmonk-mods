package dev.sighmonk.tokens;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.fml.loading.FMLPaths;

/**
 * Reads {@code config/sighmonk_tokens.json} so the pack can change which categories the
 * token menu offers without a rebuild. Missing or broken entries fall back to the defaults.
 */
public final class TokenConfig {
    private static final String FILE_NAME = "sighmonk_tokens.json";
    private static final String DEFAULT_NAMESPACE = "puffish_skills";
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    private static final TokenConfig DEFAULTS = new TokenConfig(
            Set.of(id("base")),
            Set.of(),
            Set.of(id("dragon")),
            List.of("sighmonk_class_%s", "sighmonk_tree_%s"));

    private static volatile TokenConfig loaded = DEFAULTS;

    private final Set<ResourceLocation> alwaysListed;
    private final Set<ResourceLocation> hidden;
    private final Set<ResourceLocation> dragonTokenListed;
    private final List<String> tagTemplates;

    private TokenConfig(Set<ResourceLocation> alwaysListed, Set<ResourceLocation> hidden,
                        Set<ResourceLocation> dragonTokenListed, List<String> tagTemplates) {
        this.alwaysListed = alwaysListed;
        this.hidden = hidden;
        this.dragonTokenListed = dragonTokenListed;
        this.tagTemplates = tagTemplates;
    }

    public static TokenConfig get() {
        return loaded;
    }

    /** The shipped rule table, used when the config file is missing and by the gametests. */
    static TokenConfig defaults() {
        return DEFAULTS;
    }

    public static void load() {
        Path path = FMLPaths.CONFIGDIR.get().resolve(FILE_NAME);
        if (!Files.exists(path)) {
            writeDefaults(path);
            loaded = DEFAULTS;
            return;
        }
        loaded = read(path);
    }

    public Set<ResourceLocation> alwaysListed() {
        return alwaysListed;
    }

    public Set<ResourceLocation> hidden() {
        return hidden;
    }

    /** Categories only a dragon token may reach; a skill token is refused for every one of them. */
    public Set<ResourceLocation> dragonTokenListed() {
        return dragonTokenListed;
    }

    public List<String> tagTemplates() {
        return tagTemplates;
    }

    private static TokenConfig read(Path path) {
        try (Reader reader = Files.newBufferedReader(path, StandardCharsets.UTF_8)) {
            JsonElement element = JsonParser.parseReader(reader);
            if (!element.isJsonObject()) {
                SighmonkTokens.LOGGER.warn("{} is not a JSON object, using token defaults", path);
                return DEFAULTS;
            }
            JsonObject json = element.getAsJsonObject();
            return new TokenConfig(
                    readIds(json, "always_listed", DEFAULTS.alwaysListed),
                    readIds(json, "hidden", DEFAULTS.hidden),
                    readIds(json, "dragon_token_listed", DEFAULTS.dragonTokenListed),
                    readStrings(json, "tag_templates", DEFAULTS.tagTemplates));
        } catch (IOException | RuntimeException exception) {
            SighmonkTokens.LOGGER.warn("Could not read {}, using token defaults", path, exception);
            return DEFAULTS;
        }
    }

    private static Set<ResourceLocation> readIds(JsonObject json, String key,
                                                 Set<ResourceLocation> fallback) {
        JsonElement element = json.get(key);
        if (element == null || !element.isJsonArray()) {
            return fallback;
        }
        Set<ResourceLocation> ids = new LinkedHashSet<>();
        for (JsonElement entry : element.getAsJsonArray()) {
            if (!entry.isJsonPrimitive()) {
                continue;
            }
            ResourceLocation parsed = id(entry.getAsString());
            if (parsed == null) {
                SighmonkTokens.LOGGER.warn("Ignoring invalid category id '{}' in {}", entry, key);
                continue;
            }
            ids.add(parsed);
        }
        return Set.copyOf(ids);
    }

    private static List<String> readStrings(JsonObject json, String key, List<String> fallback) {
        JsonElement element = json.get(key);
        if (element == null || !element.isJsonArray()) {
            return fallback;
        }
        List<String> values = new ArrayList<>();
        for (JsonElement entry : element.getAsJsonArray()) {
            if (entry.isJsonPrimitive() && !entry.getAsString().isBlank()) {
                values.add(entry.getAsString());
            }
        }
        return List.copyOf(values);
    }

    private static ResourceLocation id(String value) {
        String trimmed = value.trim();
        String normalized = trimmed.indexOf(':') >= 0 ? trimmed : DEFAULT_NAMESPACE + ":" + trimmed;
        return ResourceLocation.tryParse(normalized);
    }

    private static void writeDefaults(Path path) {
        JsonObject json = new JsonObject();
        json.add("always_listed", idsToJson(DEFAULTS.alwaysListed));
        json.add("hidden", idsToJson(DEFAULTS.hidden));
        json.add("dragon_token_listed", idsToJson(DEFAULTS.dragonTokenListed));
        JsonArray templates = new JsonArray();
        DEFAULTS.tagTemplates.forEach(templates::add);
        json.add("tag_templates", templates);
        try {
            Files.createDirectories(path.getParent());
            try (Writer writer = Files.newBufferedWriter(path, StandardCharsets.UTF_8)) {
                GSON.toJson(json, writer);
            }
            SighmonkTokens.LOGGER.info("Wrote default token config to {}", path);
        } catch (IOException exception) {
            SighmonkTokens.LOGGER.warn("Could not write default token config to {}", path, exception);
        }
    }

    private static JsonArray idsToJson(Set<ResourceLocation> ids) {
        JsonArray array = new JsonArray();
        ids.forEach(id -> array.add(id.toString()));
        return array;
    }
}
