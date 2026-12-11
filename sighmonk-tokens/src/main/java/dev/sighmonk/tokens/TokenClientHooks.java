package dev.sighmonk.tokens;

import java.util.function.Consumer;

/** Keeps common payload classes free of client-only references. */
public final class TokenClientHooks {
    private static Consumer<PointsUpdatedPayload> updateHandler = payload -> {
    };

    public static void setUpdateHandler(Consumer<PointsUpdatedPayload> handler) {
        updateHandler = handler;
    }

    public static void handleUpdate(PointsUpdatedPayload payload) {
        updateHandler.accept(payload);
    }

    private TokenClientHooks() {
    }
}
