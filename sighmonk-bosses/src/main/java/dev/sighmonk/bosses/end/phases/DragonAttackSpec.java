package dev.sighmonk.bosses.end.phases;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.util.ArrayList;
import java.util.List;
import org.jetbrains.annotations.Nullable;

/**
 * One entry of a phase attack table. The shared knobs live in named fields; anything an individual
 * attack needs on top of them is read from {@link #params()} so the JSON stays readable.
 */
public record DragonAttackSpec(
        String id,
        DragonAttackType type,
        int cooldownTicks,
        int weight,
        int telegraphTicks,
        int durationTicks,
        double damage,
        double radius,
        double speed,
        JsonObject params) {

    public int intParam(String name, int fallback) {
        return params.has(name) ? params.get(name).getAsInt() : fallback;
    }

    public double doubleParam(String name, double fallback) {
        return params.has(name) ? params.get(name).getAsDouble() : fallback;
    }

    public String stringParam(String name, String fallback) {
        return params.has(name) ? params.get(name).getAsString() : fallback;
    }

    public List<String> stringList(String name) {
        List<String> values = new ArrayList<>();
        if (!params.has(name) || !params.get(name).isJsonArray()) {
            return values;
        }
        JsonArray array = params.getAsJsonArray(name);
        for (JsonElement element : array) {
            values.add(element.getAsString());
        }
        return values;
    }

    @Nullable
    public String nullableStringParam(String name) {
        return params.has(name) && !params.get(name).isJsonNull() ? params.get(name).getAsString() : null;
    }
}
