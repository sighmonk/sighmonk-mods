// Derived from alchemyyy/InteractiveAchievmentMessages (MIT, Copyright (c) 2026 Alchemyyy).
// Modified for Sighmonk Advancements. See LICENSE and THIRD-PARTY-NOTICES.md.

package dev.sighmonk.advancements;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import net.neoforged.fml.loading.FMLPaths;

/**
 * Reads {@code config/sighmonk_advancements.json}. Missing or broken keys fall back to the
 * defaults and are logged.
 */
public record AdvancementConfig(boolean showAllInLocalChat, boolean focusLastEarnedOnOpen,
                                int flashTicks) {
    private static final String FILE_NAME = "sighmonk_advancements.json";
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final AdvancementConfig DEFAULTS = new AdvancementConfig(true, true, 160);

    private static volatile AdvancementConfig loaded = DEFAULTS;

    public static AdvancementConfig get() {
        return loaded;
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

    private static AdvancementConfig read(Path path) {
        try (Reader reader = Files.newBufferedReader(path, StandardCharsets.UTF_8)) {
            JsonElement element = JsonParser.parseReader(reader);
            if (!element.isJsonObject()) {
                SighmonkAdvancements.LOGGER.warn("{} is not a JSON object, using advancement defaults", path);
                return DEFAULTS;
            }
            JsonObject json = element.getAsJsonObject();
            return new AdvancementConfig(
                    readBoolean(json, "show_all_in_local_chat", DEFAULTS.showAllInLocalChat),
                    readBoolean(json, "focus_last_earned_on_open", DEFAULTS.focusLastEarnedOnOpen),
                    readTicks(json, "flash_ticks", DEFAULTS.flashTicks));
        } catch (IOException | RuntimeException exception) {
            SighmonkAdvancements.LOGGER.warn("Could not read {}, using advancement defaults", path, exception);
            return DEFAULTS;
        }
    }

    private static boolean readBoolean(JsonObject json, String key, boolean fallback) {
        JsonElement element = json.get(key);
        if (element == null || !element.isJsonPrimitive()) {
            return fallback;
        }
        try {
            return element.getAsBoolean();
        } catch (RuntimeException exception) {
            SighmonkAdvancements.LOGGER.warn("Ignoring non-boolean value for {}: {}", key, element);
            return fallback;
        }
    }

    private static int readTicks(JsonObject json, String key, int fallback) {
        JsonElement element = json.get(key);
        if (element == null || !element.isJsonPrimitive()) {
            return fallback;
        }
        try {
            int ticks = element.getAsInt();
            return ticks > 0 ? ticks : fallback;
        } catch (RuntimeException exception) {
            SighmonkAdvancements.LOGGER.warn("Ignoring non-integer value for {}: {}", key, element);
            return fallback;
        }
    }

    private static void writeDefaults(Path path) {
        JsonObject json = new JsonObject();
        json.addProperty("show_all_in_local_chat", DEFAULTS.showAllInLocalChat);
        json.addProperty("focus_last_earned_on_open", DEFAULTS.focusLastEarnedOnOpen);
        json.addProperty("flash_ticks", DEFAULTS.flashTicks);
        try {
            Files.createDirectories(path.getParent());
            try (Writer writer = Files.newBufferedWriter(path, StandardCharsets.UTF_8)) {
                GSON.toJson(json, writer);
            }
            SighmonkAdvancements.LOGGER.info("Wrote default advancement config to {}", path);
        } catch (IOException exception) {
            SighmonkAdvancements.LOGGER.warn("Could not write default advancement config to {}", path, exception);
        }
    }
}
