package dev.sighmonk.summons;

import java.util.function.Consumer;

/** Keeps common payload classes free of client-only references. */
public final class SummonClientHooks {
    private static Consumer<SummonStatePayload> stateHandler = payload -> {
    };
    private static Consumer<SummonRosterPayload> rosterHandler = payload -> {
    };
    private static Consumer<SummonDetailPayload> detailHandler = payload -> {
    };
    private static Consumer<SummonSettingsPayload> settingsHandler = payload -> {
    };

    public static void setStateHandler(Consumer<SummonStatePayload> handler) {
        stateHandler = handler;
    }

    public static void setRosterHandler(Consumer<SummonRosterPayload> handler) {
        rosterHandler = handler;
    }

    public static void setDetailHandler(Consumer<SummonDetailPayload> handler) {
        detailHandler = handler;
    }

    public static void setSettingsHandler(Consumer<SummonSettingsPayload> handler) {
        settingsHandler = handler;
    }

    public static void handleState(SummonStatePayload payload) {
        stateHandler.accept(payload);
    }

    public static void handleRoster(SummonRosterPayload payload) {
        rosterHandler.accept(payload);
    }

    public static void handleDetail(SummonDetailPayload payload) {
        detailHandler.accept(payload);
    }

    public static void handleSettings(SummonSettingsPayload payload) {
        settingsHandler.accept(payload);
    }

    private SummonClientHooks() {
    }
}
