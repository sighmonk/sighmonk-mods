package dev.sighmonk.summons.client;

import dev.sighmonk.summons.SummonStatePayload;
import java.util.List;
import java.util.Set;
import java.util.UUID;

public final class SummonClientState {
    private static int recallReadyTicks;
    private static String activeOrder = "follow";
    private static int summonCount;
    private static boolean smartActive;
    private static List<String> unlockedOrders = List.of();
    private static List<String> lockedOrders = List.of();
    private static boolean hasControlItem = true;
    private static Set<UUID> summonIds = Set.of();

    public static void update(SummonStatePayload payload) {
        recallReadyTicks = Math.max(0, payload.recallReadyTicks());
        activeOrder = payload.activeOrder();
        summonCount = payload.summonCount();
        smartActive = payload.smartActive();
        unlockedOrders = payload.unlockedOrders();
        lockedOrders = payload.lockedOrders();
        hasControlItem = payload.hasControlItem();
        summonIds = Set.copyOf(payload.summonIds());
    }

    public static void tick() {
        if (recallReadyTicks > 0) {
            recallReadyTicks--;
        }
    }

    public static int recallReadyTicks() {
        return recallReadyTicks;
    }

    public static String activeOrder() {
        return activeOrder;
    }

    public static int summonCount() {
        return summonCount;
    }

    public static boolean smartActive() {
        return smartActive;
    }

    public static List<String> unlockedOrders() {
        return unlockedOrders;
    }

    public static List<String> lockedOrders() {
        return lockedOrders;
    }

    public static boolean hasControlItem() {
        return hasControlItem;
    }

    public static Set<UUID> summonIds() {
        return summonIds;
    }

    private SummonClientState() {
    }
}
