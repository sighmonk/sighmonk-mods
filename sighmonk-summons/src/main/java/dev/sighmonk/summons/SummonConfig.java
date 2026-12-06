package dev.sighmonk.summons;

import net.neoforged.neoforge.common.ModConfigSpec;

public final class SummonConfig {
    public static final ModConfigSpec SPEC;

    public static final ModConfigSpec.BooleanValue ORDER_FOLLOW;
    public static final ModConfigSpec.BooleanValue ORDER_STAY;
    public static final ModConfigSpec.BooleanValue ORDER_ATTACK;
    public static final ModConfigSpec.BooleanValue ORDER_GOTO;
    public static final ModConfigSpec.BooleanValue ORDER_GUARD;
    public static final ModConfigSpec.BooleanValue ORDER_PASSIVE;
    public static final ModConfigSpec.BooleanValue ORDER_RECALL;

    public static final ModConfigSpec.DoubleValue STAY_LEASH_RADIUS;
    public static final ModConfigSpec.DoubleValue STAY_ARRIVE_RADIUS;
    public static final ModConfigSpec.DoubleValue GOTO_ARRIVE_RADIUS;
    public static final ModConfigSpec.DoubleValue GUARD_RADIUS;
    public static final ModConfigSpec.DoubleValue GUARD_ENGAGE_RADIUS;
    public static final ModConfigSpec.IntValue RECALL_COOLDOWN_SECONDS;
    public static final ModConfigSpec.BooleanValue ATTACK_REQUIRES_LINE_OF_SIGHT;
    public static final ModConfigSpec.DoubleValue COMMAND_REACH;

    static {
        ModConfigSpec.Builder builder = new ModConfigSpec.Builder();

        builder.comment("Toggle individual orders. A disabled order is rejected by /summons.").push("orders");
        ORDER_FOLLOW = builder.define("follow", true);
        ORDER_STAY = builder.define("stay", true);
        ORDER_ATTACK = builder.define("attack", true);
        ORDER_GOTO = builder.define("goto", true);
        ORDER_GUARD = builder.define("guard", true);
        ORDER_PASSIVE = builder.define("passive", true);
        ORDER_RECALL = builder.define("recall", true);
        builder.pop();

        builder.comment("Distances are in blocks, cooldown in seconds.").push("behaviour");
        STAY_LEASH_RADIUS = builder.defineInRange("stay_leash_radius", 16.0D, 1.0D, 64.0D);
        STAY_ARRIVE_RADIUS = builder.defineInRange("stay_arrive_radius", 2.0D, 0.5D, 8.0D);
        GOTO_ARRIVE_RADIUS = builder.defineInRange("goto_arrive_radius", 2.0D, 0.5D, 8.0D);
        GUARD_RADIUS = builder.defineInRange("guard_radius", 6.0D, 2.0D, 32.0D);
        GUARD_ENGAGE_RADIUS = builder.defineInRange("guard_engage_radius", 12.0D, 2.0D, 48.0D);
        RECALL_COOLDOWN_SECONDS = builder.defineInRange("recall_cooldown_seconds", 30, 0, 3600);
        ATTACK_REQUIRES_LINE_OF_SIGHT = builder.define("attack_requires_line_of_sight", true);
        COMMAND_REACH = builder.defineInRange("command_reach", 32.0D, 4.0D, 128.0D);
        builder.pop();

        SPEC = builder.build();
    }

    private SummonConfig() {
    }
}
