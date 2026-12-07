package dev.sighmonk.summons;

import net.neoforged.neoforge.common.ModConfigSpec;

/** Client-only sound settings, changed from the roster settings screen. */
public final class SummonClientConfig {
    public static final ModConfigSpec SPEC;

    public static final ModConfigSpec.DoubleValue SUMMON_VOLUME;
    public static final ModConfigSpec.BooleanValue VOLUME_IDLE;
    public static final ModConfigSpec.BooleanValue VOLUME_STEPS;
    public static final ModConfigSpec.BooleanValue VOLUME_ATTACK;
    public static final ModConfigSpec.BooleanValue VOLUME_HURT;
    public static final ModConfigSpec.BooleanValue VOLUME_OTHER;

    static {
        ModConfigSpec.Builder builder = new ModConfigSpec.Builder();
        builder.comment(
                "Client-side volume for your own summons and pets.",
                "The slider only scales the groups checked below; unchecked groups stay at full volume.")
                .push("sound");
        SUMMON_VOLUME = builder.comment("0 is muted, 1 is full volume.")
                .defineInRange("summon_volume", 0.0D, 0.0D, 1.0D);
        VOLUME_IDLE = builder.comment("Scale idle and ambient sounds.")
                .define("volume_idle", true);
        VOLUME_STEPS = builder.comment("Scale footsteps.")
                .define("volume_steps", false);
        VOLUME_ATTACK = builder.comment("Scale attack and charge sounds.")
                .define("volume_attack", false);
        VOLUME_HURT = builder.comment("Scale hurt and death sounds.")
                .define("volume_hurt", false);
        VOLUME_OTHER = builder.comment("Scale every other sound, including growls and howls.")
                .define("volume_other", false);
        builder.pop();
        SPEC = builder.build();
    }

    private SummonClientConfig() {
    }
}
