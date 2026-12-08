package dev.sighmonk.summons;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import org.jetbrains.annotations.Nullable;

/**
 * Per-player summon options. Absent entries fall back to the common config, which also covers
 * owners that are not {@link ServerPlayer}s in tests and creative setups.
 */
public final class SummonPlayerSettings {
    private static final String KEY = "sighmonk_summons_settings";
    private static final String GLOW_MOBS = "glow_mobs";
    private static final String GLOW_PETS = "glow_pets";
    private static final String INCLUDE_PETS_IN_ROSTER = "include_pets_in_roster";
    private static final String FRIENDLY_FIRE = "friendly_fire";
    private static final String ATTACK_PASSIVE_MOBS = "attack_passive_mobs";
    private static final String PVP = "pvp";

    public static SummonSettings defaults() {
        return new SummonSettings(
                SummonConfig.GLOW_ENABLED.get(),
                SummonConfig.GLOW_PETS.get(),
                SummonConfig.INCLUDE_PETS_IN_ROSTER.get(),
                SummonConfig.FRIENDLY_FIRE.get(),
                SummonConfig.ATTACK_PASSIVE_MOBS.get(),
                SummonConfig.AGGRESSIVE_TARGETS_PLAYERS.get());
    }

    public static SummonSettings read(@Nullable LivingEntity owner) {
        return owner instanceof ServerPlayer player ? read(player) : defaults();
    }

    public static SummonSettings read(ServerPlayer player) {
        CompoundTag tag = player.getPersistentData();
        if (!tag.contains(KEY)) {
            return defaults();
        }
        CompoundTag data = tag.getCompound(KEY);
        SummonSettings defaults = defaults();
        return new SummonSettings(
                data.contains(GLOW_MOBS) ? data.getBoolean(GLOW_MOBS) : defaults.glowMobs(),
                data.contains(GLOW_PETS) ? data.getBoolean(GLOW_PETS) : defaults.glowPets(),
                data.contains(INCLUDE_PETS_IN_ROSTER)
                        ? data.getBoolean(INCLUDE_PETS_IN_ROSTER)
                        : defaults.includePetsInRoster(),
                data.contains(FRIENDLY_FIRE) ? data.getBoolean(FRIENDLY_FIRE) : defaults.friendlyFire(),
                data.contains(ATTACK_PASSIVE_MOBS)
                        ? data.getBoolean(ATTACK_PASSIVE_MOBS)
                        : defaults.attackPassiveMobs(),
                data.contains(PVP) ? data.getBoolean(PVP) : defaults.pvp());
    }

    public static void write(ServerPlayer player, SummonSettings settings) {
        CompoundTag data = new CompoundTag();
        data.putBoolean(GLOW_MOBS, settings.glowMobs());
        data.putBoolean(GLOW_PETS, settings.glowPets());
        data.putBoolean(INCLUDE_PETS_IN_ROSTER, settings.includePetsInRoster());
        data.putBoolean(FRIENDLY_FIRE, settings.friendlyFire());
        data.putBoolean(ATTACK_PASSIVE_MOBS, settings.attackPassiveMobs());
        data.putBoolean(PVP, settings.pvp());
        player.getPersistentData().put(KEY, data);
    }

    public static boolean glowMobs(@Nullable LivingEntity owner) {
        return read(owner).glowMobs();
    }

    public static boolean glowPets(@Nullable LivingEntity owner) {
        return read(owner).glowPets();
    }

    public static boolean includePetsInRoster(ServerPlayer player) {
        return read(player).includePetsInRoster();
    }

    public static boolean friendlyFire(@Nullable LivingEntity owner) {
        return read(owner).friendlyFire();
    }

    public static boolean attackPassiveMobs(@Nullable LivingEntity owner) {
        return read(owner).attackPassiveMobs();
    }

    public static boolean pvp(@Nullable LivingEntity owner) {
        return read(owner).pvp();
    }

    private SummonPlayerSettings() {
    }
}
