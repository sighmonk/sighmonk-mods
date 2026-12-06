package dev.sighmonk.summons;

import java.util.Arrays;
import java.util.Optional;

public enum SummonOrder {
    FOLLOW("follow"),
    STAY("stay"),
    ATTACK("attack"),
    GOTO("goto"),
    GUARD("guard"),
    PASSIVE("passive");

    private final String id;

    SummonOrder(String id) {
        this.id = id;
    }

    public String id() {
        return id;
    }

    public static Optional<SummonOrder> byId(String id) {
        return Arrays.stream(values()).filter(order -> order.id.equals(id)).findFirst();
    }
}
