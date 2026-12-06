package dev.sighmonk.summons;

import java.util.function.Consumer;

/** Keeps common payload classes free of client-only references. */
public final class SummonClientHooks {
    private static Consumer<SummonStatePayload> stateHandler = payload -> {
    };
    private static Consumer<SummonRosterPayload> rosterHandler = payload -> {
    };

    public static void setStateHandler(Consumer<SummonStatePayload> handler) {
        stateHandler = handler;
    }

    public static void setRosterHandler(Consumer<SummonRosterPayload> handler) {
        rosterHandler = handler;
    }

    public static void handleState(SummonStatePayload payload) {
        stateHandler.accept(payload);
    }

    public static void handleRoster(SummonRosterPayload payload) {
        rosterHandler.accept(payload);
    }

    private SummonClientHooks() {
    }
}
