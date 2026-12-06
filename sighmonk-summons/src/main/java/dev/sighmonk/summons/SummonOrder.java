package dev.sighmonk.summons;

import java.util.Arrays;
import java.util.Optional;

public enum SummonOrder {
    FOLLOW("follow", 0xFF55FF55),
    STAY("stay", 0xFF55AAFF),
    GUARD("guard", 0xFFFFC94D),
    AGGRESSIVE("aggressive", 0xFFFF5555);

    public static final String RECALL_ID = "recall";

    private final String id;
    private final int color;

    SummonOrder(String id, int color) {
        this.id = id;
        this.color = color;
    }

    public String id() {
        return id;
    }

    public int color() {
        return color;
    }

    public static Optional<SummonOrder> byId(String id) {
        return Arrays.stream(values()).filter(order -> order.id.equals(id)).findFirst();
    }

    /** Reads stored orders, migrating the removed attack/goto/passive stances to follow. */
    public static SummonOrder byStoredId(String id) {
        return byId(id).orElse(FOLLOW);
    }
}
