package dev.sighmonk.summons;

import java.util.Arrays;
import java.util.Optional;

public enum SummonRole {
    DEFEND("defend"),
    ATTACK("attack");

    private final String id;

    SummonRole(String id) {
        this.id = id;
    }

    public String id() {
        return id;
    }

    public SummonRole opposite() {
        return this == DEFEND ? ATTACK : DEFEND;
    }

    public static Optional<SummonRole> byId(String id) {
        return Arrays.stream(values()).filter(role -> role.id.equals(id)).findFirst();
    }
}
