package dev.sighmonk.summons;

import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.scores.PlayerTeam;
import net.minecraft.world.scores.Scoreboard;
import org.jetbrains.annotations.Nullable;

/**
 * Outlines owned summons with a scoreboard team colour that matches their order. The team the
 * entity was in before is stored on the entity so turning the feature off restores it.
 */
public final class SummonGlowService {
    public static final String TEAM_PREFIX = "sighmonk_";
    private static final String TEAM_KEY = "sighmonk_glow_team";
    private static final String PREV_TEAM = "sighmonk_glow_prev_team";
    private static final String PREV_GLOW = "sighmonk_glow_prev_glow";

    public static void refresh(Mob mob) {
        refresh(mob, SummonSources.ownerOf(mob));
    }

    static void refresh(Mob mob, @Nullable LivingEntity owner) {
        if (mob.level().isClientSide()) {
            return;
        }
        SummonOrderData data = SummonOrderData.read(mob);
        if (SummonSources.isSitting(mob) || data.order() == SummonOrder.FOLLOW
                || !shouldGlow(mob, owner)) {
            clear(mob);
            return;
        }
        apply(mob, data.order());
    }

    public static void clear(Mob mob) {
        CompoundTag tag = mob.getPersistentData();
        if (!tag.contains(TEAM_KEY)) {
            return;
        }
        if (mob.level() instanceof ServerLevel level) {
            Scoreboard scoreboard = level.getScoreboard();
            scoreboard.removePlayerFromTeam(mob.getScoreboardName());
            String previous = tag.getString(PREV_TEAM);
            PlayerTeam previousTeam = previous.isEmpty() ? null : scoreboard.getPlayerTeam(previous);
            if (previousTeam != null) {
                scoreboard.addPlayerToTeam(mob.getScoreboardName(), previousTeam);
            }
        }
        mob.setGlowingTag(tag.getBoolean(PREV_GLOW));
        tag.remove(TEAM_KEY);
        tag.remove(PREV_TEAM);
        tag.remove(PREV_GLOW);
    }

    private static void apply(Mob mob, SummonOrder order) {
        if (!(mob.level() instanceof ServerLevel level)) {
            return;
        }
        Scoreboard scoreboard = level.getScoreboard();
        String teamName = teamName(order);
        PlayerTeam team = scoreboard.getPlayerTeam(teamName);
        if (team == null) {
            team = scoreboard.addPlayerTeam(teamName);
        }
        team.setColor(color(order));
        CompoundTag tag = mob.getPersistentData();
        if (!tag.contains(TEAM_KEY)) {
            PlayerTeam current = mob.getTeam();
            tag.putString(PREV_TEAM, current == null ? "" : current.getName());
            tag.putBoolean(PREV_GLOW, mob.hasGlowingTag());
        }
        tag.putString(TEAM_KEY, teamName);
        scoreboard.addPlayerToTeam(mob.getScoreboardName(), team);
        mob.setGlowingTag(true);
    }

    private static boolean shouldGlow(Mob mob, @Nullable LivingEntity owner) {
        boolean summon = SummonSources.IRONS.equals(SummonSources.sourceLabel(mob));
        return summon ? SummonPlayerSettings.glowMobs(owner) : SummonPlayerSettings.glowPets(owner);
    }

    private static String teamName(SummonOrder order) {
        return TEAM_PREFIX + order.id();
    }

    private static ChatFormatting color(SummonOrder order) {
        String name = switch (order) {
            case FOLLOW -> SummonConfig.GLOW_COLOR_FOLLOW.get();
            case STAY -> SummonConfig.GLOW_COLOR_STAY.get();
            case GUARD -> SummonConfig.GLOW_COLOR_GUARD.get();
            case AGGRESSIVE -> SummonConfig.GLOW_COLOR_AGGRESSIVE.get();
        };
        ChatFormatting parsed = ChatFormatting.getByName(name);
        return parsed != null && parsed.isColor() ? parsed : fallbackColor(order);
    }

    private static ChatFormatting fallbackColor(SummonOrder order) {
        return switch (order) {
            case FOLLOW -> ChatFormatting.GREEN;
            case STAY -> ChatFormatting.YELLOW;
            case GUARD -> ChatFormatting.BLUE;
            case AGGRESSIVE -> ChatFormatting.RED;
        };
    }

    private SummonGlowService() {
    }
}
