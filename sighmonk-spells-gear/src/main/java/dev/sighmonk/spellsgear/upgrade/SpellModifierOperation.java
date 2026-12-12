package dev.sighmonk.spellsgear.upgrade;

import java.util.Arrays;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * How a single spell modifier combines with the value produced by Iron's Spells.
 *
 * <p>{@link #ADDITION} is applied before every {@link #MULTIPLY_TOTAL}, matching the order used by
 * vanilla attribute modifiers: {@code (base + additions) * (1 + each multiplier)}.
 */
public enum SpellModifierOperation {
    ADDITION("addition"),
    MULTIPLY_TOTAL("multiply_total");

    private final String id;

    SpellModifierOperation(String id) {
        this.id = id;
    }

    public String id() {
        return id;
    }

    public static Optional<SpellModifierOperation> byId(String id) {
        for (SpellModifierOperation operation : values()) {
            if (operation.id.equals(id)) {
                return Optional.of(operation);
            }
        }
        return Optional.empty();
    }

    public static String ids() {
        return Arrays.stream(values()).map(SpellModifierOperation::id).collect(Collectors.joining(", "));
    }
}
