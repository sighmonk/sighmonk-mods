package dev.sighmonk.summons;

import java.util.UUID;
import java.util.function.Consumer;
import java.util.function.Predicate;

/** Keeps common payload classes free of client-only references. */
public final class SummonClientHooks {
    private static Predicate<UUID> ownedSummon = id -> false;
    private static Consumer<SummonStatePayload> stateHandler = payload -> {
    };
    private static Consumer<SummonRosterPayload> rosterHandler = payload -> {
    };
    private static Consumer<SummonDetailPayload> detailHandler = payload -> {
    };

    public static void setStateHandler(Consumer<SummonStatePayload> handler) {
        stateHandler = handler;
    }

    public static void setOwnedSummon(Predicate<UUID> predicate) {
        ownedSummon = predicate;
    }

    public static boolean isOwnedSummon(UUID id) {
        return ownedSummon.test(id);
    }

    public static void setRosterHandler(Consumer<SummonRosterPayload> handler) {
        rosterHandler = handler;
    }

    public static void setDetailHandler(Consumer<SummonDetailPayload> handler) {
        detailHandler = handler;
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

    private SummonClientHooks() {
    }
}
