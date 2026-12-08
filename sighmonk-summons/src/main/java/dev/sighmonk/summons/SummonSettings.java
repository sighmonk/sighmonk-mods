package dev.sighmonk.summons;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;

/** Per-player options edited from the summon settings screen. */
public record SummonSettings(
        boolean glowMobs,
        boolean glowPets,
        boolean includePetsInRoster,
        boolean friendlyFire,
        boolean attackPassiveMobs,
        boolean pvp) {

    public static final StreamCodec<FriendlyByteBuf, SummonSettings> STREAM_CODEC = StreamCodec.of(
            SummonSettings::encode,
            SummonSettings::decode);

    private static void encode(FriendlyByteBuf buf, SummonSettings settings) {
        buf.writeBoolean(settings.glowMobs);
        buf.writeBoolean(settings.glowPets);
        buf.writeBoolean(settings.includePetsInRoster);
        buf.writeBoolean(settings.friendlyFire);
        buf.writeBoolean(settings.attackPassiveMobs);
        buf.writeBoolean(settings.pvp);
    }

    private static SummonSettings decode(FriendlyByteBuf buf) {
        return new SummonSettings(
                buf.readBoolean(),
                buf.readBoolean(),
                buf.readBoolean(),
                buf.readBoolean(),
                buf.readBoolean(),
                buf.readBoolean());
    }

    public static SummonSettings defaults() {
        return new SummonSettings(true, true, true, false, false, false);
    }

    public SummonSettings withGlowMobs(boolean value) {
        return new SummonSettings(value, glowPets, includePetsInRoster, friendlyFire,
                attackPassiveMobs, pvp);
    }

    public SummonSettings withGlowPets(boolean value) {
        return new SummonSettings(glowMobs, value, includePetsInRoster, friendlyFire,
                attackPassiveMobs, pvp);
    }

    public SummonSettings withIncludePetsInRoster(boolean value) {
        return new SummonSettings(glowMobs, glowPets, value, friendlyFire,
                attackPassiveMobs, pvp);
    }

    public SummonSettings withFriendlyFire(boolean value) {
        return new SummonSettings(glowMobs, glowPets, includePetsInRoster, value,
                attackPassiveMobs, pvp);
    }

    public SummonSettings withAttackPassiveMobs(boolean value) {
        return new SummonSettings(glowMobs, glowPets, includePetsInRoster, friendlyFire,
                value, pvp);
    }

    public SummonSettings withPvp(boolean value) {
        return new SummonSettings(glowMobs, glowPets, includePetsInRoster, friendlyFire,
                attackPassiveMobs, value);
    }
}
