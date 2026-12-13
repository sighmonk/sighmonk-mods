package dev.sighmonk.bosses.end;

import java.util.function.Consumer;

/** Keeps the payload class free of client-only references; the client wires its handler on load. */
public final class DragonPhaseClientHooks {
    private static Consumer<DragonPhasePayload> handler = payload -> {
    };

    public static void setHandler(Consumer<DragonPhasePayload> handler) {
        DragonPhaseClientHooks.handler = handler;
    }

    public static void handle(DragonPhasePayload payload) {
        handler.accept(payload);
    }

    private DragonPhaseClientHooks() {
    }
}
