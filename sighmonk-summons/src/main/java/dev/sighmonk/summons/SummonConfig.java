package dev.sighmonk.summons;

import java.util.List;
import net.neoforged.neoforge.common.ModConfigSpec;

public final class SummonConfig {
    public static final ModConfigSpec SPEC;

    public static final ModConfigSpec.BooleanValue ORDER_FOLLOW;
    public static final ModConfigSpec.BooleanValue ORDER_STAY;
    public static final ModConfigSpec.BooleanValue ORDER_GUARD;
    public static final ModConfigSpec.BooleanValue ORDER_AGGRESSIVE;
    public static final ModConfigSpec.BooleanValue ORDER_RECALL;

    public static final ModConfigSpec.DoubleValue STAY_LEASH_RADIUS;
    public static final ModConfigSpec.DoubleValue STAY_ARRIVE_RADIUS;
    public static final ModConfigSpec.DoubleValue GUARD_RADIUS;
    public static final ModConfigSpec.DoubleValue GUARD_ENGAGE_RADIUS;
    public static final ModConfigSpec.BooleanValue GUARD_PROJECTILE_SCREENING;
    public static final ModConfigSpec.DoubleValue GUARD_PROJECTILE_RADIUS;
    public static final ModConfigSpec.BooleanValue GUARD_ONLY_RETALIATE;
    public static final ModConfigSpec.IntValue GUARD_THREAT_MEMORY_SECONDS;
    public static final ModConfigSpec.BooleanValue FOLLOW_FOCUS_ENABLED;
    public static final ModConfigSpec.DoubleValue FOLLOW_FOCUS_RADIUS;
    public static final ModConfigSpec.IntValue FOLLOW_FOCUS_TIMEOUT_SECONDS;
    public static final ModConfigSpec.DoubleValue AGGRESSIVE_RADIUS;
    public static final ModConfigSpec.BooleanValue AGGRESSIVE_TARGETS_PLAYERS;
    public static final ModConfigSpec.ConfigValue<List<? extends String>> AGGRESSIVE_EXCLUDED_ENTITIES;
    public static final ModConfigSpec.ConfigValue<List<? extends String>> CONTROLLABLE_PETS;
    public static final ModConfigSpec.BooleanValue CONTROL_ALL_OWNED_PETS;
    public static final ModConfigSpec.DoubleValue PET_SCAN_RADIUS;
    public static final ModConfigSpec.BooleanValue SUNSTRIKE_FRIENDLY_FIRE;
    public static final ModConfigSpec.IntValue RECALL_COOLDOWN_SECONDS;
    public static final ModConfigSpec.BooleanValue SMART_MODE_ENABLED;
    public static final ModConfigSpec.BooleanValue AUTO_ROLES_ENABLED;
    public static final ModConfigSpec.IntValue AUTO_ROLES_REAPPLY_SECONDS;
    public static final ModConfigSpec.ConfigValue<List<? extends String>> GATED_ORDERS;
    public static final ModConfigSpec.ConfigValue<List<? extends String>> DEFAULT_UNLOCKED_ORDERS;
    public static final ModConfigSpec.BooleanValue REQUIRE_CONTROL_ITEM;

    public static final ModConfigSpec.BooleanValue SHOW_HUD_INDICATOR;
    public static final ModConfigSpec.BooleanValue SHOW_RECALL_COOLDOWN;
    public static final ModConfigSpec.IntValue HUD_OFFSET_X;
    public static final ModConfigSpec.IntValue HUD_OFFSET_Y;
    public static final ModConfigSpec.BooleanValue MUTE_SUMMON_IDLE_SOUNDS;
    public static final ModConfigSpec.ConfigValue<List<? extends String>> MUTED_SUMMON_SOUND_PATTERNS;

    public static final ModConfigSpec.BooleanValue GLOW_ENABLED;    public static final ModConfigSpec.BooleanValue GLOW_PETS;
    public static final ModConfigSpec.ConfigValue<String> GLOW_COLOR_FOLLOW;
    public static final ModConfigSpec.ConfigValue<String> GLOW_COLOR_STAY;
    public static final ModConfigSpec.ConfigValue<String> GLOW_COLOR_GUARD;
    public static final ModConfigSpec.ConfigValue<String> GLOW_COLOR_AGGRESSIVE;

    static {
        ModConfigSpec.Builder builder = new ModConfigSpec.Builder();

        builder.comment("Toggle individual orders. A disabled order is rejected by /summons.").push("orders");
        ORDER_FOLLOW = builder.define("follow", true);
        ORDER_STAY = builder.define("stay", true);
        ORDER_GUARD = builder.define("guard", true);
        ORDER_AGGRESSIVE = builder.define("aggressive", true);
        ORDER_RECALL = builder.define("recall", true);
        builder.pop();

        builder.comment("Distances are in blocks, cooldown in seconds.").push("behaviour");
        STAY_LEASH_RADIUS = builder.defineInRange("stay_leash_radius", 16.0D, 1.0D, 64.0D);
        STAY_ARRIVE_RADIUS = builder.defineInRange("stay_arrive_radius", 2.0D, 0.5D, 8.0D);
        GUARD_RADIUS = builder.defineInRange("guard_radius", 2.5D, 1.0D, 16.0D);
        GUARD_ENGAGE_RADIUS = builder.defineInRange("guard_engage_radius", 8.0D, 2.0D, 32.0D);
        GUARD_PROJECTILE_SCREENING = builder.comment(
                "Guard summons intercept projectiles that are flying at their owner.")
                .define("guard_projectile_screening", true);
        GUARD_PROJECTILE_RADIUS = builder.defineInRange("guard_projectile_radius", 10.0D, 4.0D, 24.0D);
        GUARD_ONLY_RETALIATE = builder.comment(
                "Defenders only fight back when the owner or a summon was attacked, or when the owner",
                "attacked a mob. Off restores the old behaviour of attacking the nearest mob in range.")
                .define("guard_only_retaliate", true);
        GUARD_THREAT_MEMORY_SECONDS = builder.defineInRange("guard_threat_memory_seconds", 10, 1, 120);
        FOLLOW_FOCUS_ENABLED = builder.comment(
                "Follow-mode summons attack whatever the owner last attacked.")
                .define("follow_focus_enabled", true);
        FOLLOW_FOCUS_RADIUS = builder.defineInRange("follow_focus_radius", 24.0D, 4.0D, 64.0D);
        FOLLOW_FOCUS_TIMEOUT_SECONDS = builder.defineInRange("follow_focus_timeout_seconds", 8, 1, 120);
        AGGRESSIVE_RADIUS = builder.defineInRange("aggressive_radius", 16.0D, 4.0D, 48.0D);
        AGGRESSIVE_TARGETS_PLAYERS = builder.comment(
                "Allow aggressive summons to attack other players. Off by default.")
                .define("aggressive_targets_players", false);
        AGGRESSIVE_EXCLUDED_ENTITIES = builder.comment(
                "Entity ids aggressive summons never attack. A trailing :* matches a whole namespace.")
                .defineListAllowEmpty("aggressive_excluded_entities", List.of(),
                        () -> "minecraft:villager", value -> value instanceof String);
        RECALL_COOLDOWN_SECONDS = builder.defineInRange("recall_cooldown_seconds", 30, 0, 3600);
        builder.pop();

        builder.comment("Owned mobs other than Iron's summons that accept orders.").push("compat");
        CONTROLLABLE_PETS = builder.comment(
                "Entity ids that may be controlled when an OwnableEntity is owned by the player.",
                "A trailing :* matches a whole namespace. The vanilla wolf, cat and parrot ids",
                "also match modded subclasses of those entities, such as improved wolves.")
                .defineListAllowEmpty("controllable_pets",
                        List.of(
                                "minecraft:wolf",
                                "minecraft:cat",
                                "minecraft:parrot",
                                "born_in_chaos_v1:controlled_baby_skeleton",
                                "born_in_chaos_v1:controlled_spiritual_assistant",
                                "alshanex_familiars:*"),
                        () -> "minecraft:wolf", value -> value instanceof String);
        CONTROL_ALL_OWNED_PETS = builder.comment(
                "Also control every owned OwnableEntity, including horses and modded pets not listed above.")
                .define("control_all_owned_pets", false);
        PET_SCAN_RADIUS = builder.defineInRange("pet_scan_radius", 48.0D, 8.0D, 128.0D);
        SUNSTRIKE_FRIENDLY_FIRE = builder.comment(
                "Allow Mowzie's Sol Visage Sunstrike to damage the caster's own summons.")
                .define("sunstrike_friendly_fire", false);
        builder.pop();

        builder.comment("Progression and the control item.").push("progression");
        SMART_MODE_ENABLED = builder.comment(
                "Allow the smart stance, which splits summons into defenders and attackers.")
                .define("smart_mode_enabled", true);
        AUTO_ROLES_ENABLED = builder.comment(
                "Assign defend/attack roles automatically to owned summons.",
                "A manual roster change overrides the automatic role until /summons auto is used.")
                .define("auto_roles_enabled", false);
        AUTO_ROLES_REAPPLY_SECONDS = builder.comment(
                "Seconds between automatic role reassignments while smart mode is active.",
                "0 applies roles only when a summon joins or smart mode is enabled.")
                .defineInRange("auto_roles_reapply_seconds", 30, 0, 3600);
        GATED_ORDERS = builder.comment(
                "Order ids that must be unlocked per player: follow, stay, guard, aggressive, recall, smart.",
                "Pufferfish Skills can grant them with a puffish_skills:command reward.")
                .defineListAllowEmpty("gated_orders", List.of(),
                        () -> SummonOrder.GUARD.id(), value -> value instanceof String);
        DEFAULT_UNLOCKED_ORDERS = builder.comment(
                "Orders every player has unlocked even when they are gated.")
                .defineListAllowEmpty("default_unlocked_orders", List.of(),
                        () -> SummonOrder.FOLLOW.id(), value -> value instanceof String);
        REQUIRE_CONTROL_ITEM = builder.comment(
                "Require the control bracelet in the inventory or a Curios slot to command summons.")
                .define("require_control_item", false);
        builder.pop();

        builder.comment("Client-side HUD options.").push("client");
        SHOW_HUD_INDICATOR = builder.define("show_hud_indicator", true);
        SHOW_RECALL_COOLDOWN = builder.define("show_recall_cooldown", true);
        HUD_OFFSET_X = builder.defineInRange("hud_offset_x", 0, -200, 200);
        HUD_OFFSET_Y = builder.defineInRange("hud_offset_y", 0, -100, 100);
        MUTE_SUMMON_IDLE_SOUNDS = builder.comment(
                "Mute idle and ambient sounds from the player's own summons. Attack, hurt and death sounds stay audible.",
                "Off by default; enable it to silence sounds whose id matches the patterns below.")
                .define("mute_summon_idle_sounds", false);
        MUTED_SUMMON_SOUND_PATTERNS = builder.comment(
                "Sound ids muted by the option above. A trailing or leading * matches any text.")
                .defineListAllowEmpty("muted_summon_sound_patterns",
                        List.of("*ambient*", "*idle*"),
                        () -> "*ambient*", value -> value instanceof String);
        builder.pop();

        builder.comment(
                "Outline owned summons with their order colour. Colours are vanilla chat colour names.",
                "The follow order never glows; it is the default state.").push("glow");
        GLOW_ENABLED = builder.define("glow_enabled", true);
        GLOW_PETS = builder.comment("Also outline tamed pets and compat summons, not only Iron's summons.")
                .define("glow_pets", true);
        GLOW_COLOR_FOLLOW = builder.define("glow_color_follow", "green");
        GLOW_COLOR_STAY = builder.define("glow_color_stay", "yellow");
        GLOW_COLOR_GUARD = builder.define("glow_color_guard", "blue");
        GLOW_COLOR_AGGRESSIVE = builder.define("glow_color_aggressive", "red");
        builder.pop();

        SPEC = builder.build();
    }

    private SummonConfig() {
    }
}
