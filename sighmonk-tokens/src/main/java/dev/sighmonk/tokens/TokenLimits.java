package dev.sighmonk.tokens;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.fml.loading.FMLPaths;

/**
 * Reads {@code spent_points_limit} from the Pufferfish category configs, because the public
 * {@code Category} API exposes the points in the pool but not the ceiling on it.
 */
public final class TokenLimits {
    private static final String NAMESPACE = "puffish_skills";
    private static final int UNKNOWN = -1;
    private static final Map<String, Cached> CACHE = new HashMap<>();

    /** The category ceiling, or {@link #UNKNOWN} when the config does not say. */
    public static int limit(ResourceLocation id) {
        if (!NAMESPACE.equals(id.getNamespace())) {
            return UNKNOWN;
        }
        Path path = FMLPaths.CONFIGDIR.get()
                .resolve("puffish_skills")
                .resolve("categories")
                .resolve(id.getPath())
                .resolve("category.json");
        try {
            long modified = Files.getLastModifiedTime(path).toMillis();
            Cached cached = CACHE.get(id.toString());
            if (cached != null && cached.modified == modified) {
                return cached.limit;
            }
            int limit = read(path);
            CACHE.put(id.toString(), new Cached(modified, limit));
            return limit;
        } catch (IOException | RuntimeException exception) {
            CACHE.put(id.toString(), new Cached(-1, UNKNOWN));
            return UNKNOWN;
        }
    }

    private static int read(Path path) throws IOException {
        try (Reader reader = Files.newBufferedReader(path, StandardCharsets.UTF_8)) {
            JsonElement root = JsonParser.parseReader(reader);
            if (!root.isJsonObject()) {
                return UNKNOWN;
            }
            JsonObject json = root.getAsJsonObject();
            JsonElement element = json.get("spent_points_limit");
            if (element == null || !element.isJsonPrimitive()) {
                return UNKNOWN;
            }
            int limit = element.getAsInt();
            return limit > 0 ? limit : UNKNOWN;
        }
    }

    private record Cached(long modified, int limit) {
    }

    private TokenLimits() {
    }
}
