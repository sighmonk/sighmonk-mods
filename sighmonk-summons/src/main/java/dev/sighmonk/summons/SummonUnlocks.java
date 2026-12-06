package dev.sighmonk.summons;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerPlayer;

public final class SummonUnlocks {
    public static final List<String> KNOWN_ORDERS = List.of(
            SummonOrder.FOLLOW.id(),
            SummonOrder.STAY.id(),
            SummonOrder.GUARD.id(),
            SummonOrder.AGGRESSIVE.id(),
            SummonOrder.RECALL_ID,
            SummonSmartMode.ORDER_ID);

    private static final String KEY = "sighmonk_summons_unlocks";

    public static boolean isGated(String order) {
        return containsIgnoreCase(SummonConfig.GATED_ORDERS.get(), order);
    }

    public static boolean isUnlocked(ServerPlayer player, String order) {
        if (!isGated(order)) {
            return true;
        }
        if (containsIgnoreCase(SummonConfig.DEFAULT_UNLOCKED_ORDERS.get(), order)) {
            return true;
        }
        return containsIgnoreCase(stored(player), order);
    }

    public static boolean unlock(ServerPlayer player, String order) {
        List<String> stored = new ArrayList<>(stored(player));
        if (containsIgnoreCase(stored, order)) {
            return false;
        }
        stored.add(order.toLowerCase(Locale.ROOT));
        save(player, stored);
        return true;
    }

    public static boolean lock(ServerPlayer player, String order) {
        List<String> stored = new ArrayList<>(stored(player));
        if (!stored.removeIf(value -> value.equalsIgnoreCase(order))) {
            return false;
        }
        save(player, stored);
        return true;
    }

    public static List<String> stored(ServerPlayer player) {
        ListTag list = player.getPersistentData().getList(KEY, Tag.TAG_STRING);
        List<String> values = new ArrayList<>(list.size());
        for (int i = 0; i < list.size(); i++) {
            values.add(list.getString(i));
        }
        return values;
    }

    public static List<String> lockedFor(ServerPlayer player) {
        return SummonConfig.GATED_ORDERS.get().stream()
                .filter(order -> !isUnlocked(player, order))
                .map(order -> order.toLowerCase(Locale.ROOT))
                .toList();
    }

    private static void save(ServerPlayer player, List<String> values) {
        ListTag list = new ListTag();
        for (String value : values) {
            list.add(StringTag.valueOf(value));
        }
        player.getPersistentData().put(KEY, list);
    }

    private static boolean containsIgnoreCase(List<? extends String> values, String target) {
        for (String value : values) {
            if (value.equalsIgnoreCase(target)) {
                return true;
            }
        }
        return false;
    }

    private SummonUnlocks() {
    }
}
