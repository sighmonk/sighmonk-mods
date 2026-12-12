package dev.sighmonk.bosses.end;

import dev.sighmonk.bosses.SighmonkBosses;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.Locale;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import org.jetbrains.annotations.Nullable;

public final class RebornBossBridge {
    public static final String BOSS_ID = "sighmonk_ender_dragon_reborn";
    private static final String API_CLASS = "com.fiw.fiw_bosses.api.FiwBossesAPI";
    private static final String BOSS_CLASS = "com.fiw.fiw_bosses.entity.BossEntity";
    private static final String BAR_FIELD = "bossBar";
    private static final String FALLBACK_NAME = "ender dragon reborn";
    private static final double FIGHT_START_RADIUS = 64.0D;
    private static final Method GET_BOSS_ID = lookup("getBossId");
    private static final Method GET_VARIANT = lookup("getVariant");
    private static final Field BOSS_BAR = lookupBar();

    @Nullable
    private static Method lookup(String name) {
        try {
            return Class.forName(API_CLASS).getMethod(name, Entity.class);
        } catch (Throwable throwable) {
            SighmonkBosses.LOGGER.info("Fiw Bosses API is unavailable ({}); falling back to the custom name", name);
            return null;
        }
    }

    /**
     * The Fiw Bosses boss bar of the boss entity. It already carries the name, colour, overlay and
     * health text from {@code config/fiw_bosses/bosses/<boss>.json}; this mod only adds the vanilla
     * dragon feel to it, so no second bar is created.
     */
    @Nullable
    private static Field lookupBar() {
        try {
            Field field = Class.forName(BOSS_CLASS).getDeclaredField(BAR_FIELD);
            field.setAccessible(true);
            return field;
        } catch (Throwable throwable) {
            SighmonkBosses.LOGGER.warn("Fiw Bosses boss bar is unavailable ({}); the boss keeps its own bar",
                    BAR_FIELD);
            return null;
        }
    }

    /** Boss music and the End fog, which the vanilla dragon bar carries and the Fiw bar does not. */
    public static void attachDragonBar(Entity boss) {
        if (BOSS_BAR == null) {
            return;
        }
        try {
            if (BOSS_BAR.get(boss) instanceof ServerBossEvent bar) {
                bar.setPlayBossMusic(true);
                bar.setCreateWorldFog(true);
            }
        } catch (Throwable throwable) {
            SighmonkBosses.LOGGER.warn("Fiw Bosses boss bar could not be adjusted", throwable);
        }
    }

    /**
     * Starts the fight the way a player does, through the public {@link Entity#interact} entry point,
     * so the boss leaves the inert spawn state and its bar becomes visible right after the ritual.
     * Without a nearby player there is nobody to see the bar, so the boss stays idle until one arrives.
     */
    public static void startFight(ServerLevel level, Entity boss) {
        ServerPlayer player = nearestPlayer(level, boss);
        if (player == null) {
            SighmonkBosses.LOGGER.info("Dragon ritual: no player within {} blocks of the reborn boss, leaving it idle",
                    (int) FIGHT_START_RADIUS);
            return;
        }
        boss.interact(player, InteractionHand.MAIN_HAND);
    }

    @Nullable
    private static ServerPlayer nearestPlayer(ServerLevel level, Entity boss) {
        ServerPlayer nearest = null;
        double best = FIGHT_START_RADIUS * FIGHT_START_RADIUS;
        for (ServerPlayer player : level.players()) {
            double distance = player.distanceToSqr(boss);
            if (distance <= best) {
                best = distance;
                nearest = player;
            }
        }
        return nearest;
    }

    @Nullable
    public static String bossId(Entity entity) {
        if (GET_BOSS_ID == null) {
            return null;
        }
        try {
            Object value = GET_BOSS_ID.invoke(null, entity);
            return value instanceof String string ? string : null;
        } catch (Throwable throwable) {
            return null;
        }
    }

    @Nullable
    public static String variant(Entity entity) {
        if (GET_VARIANT == null) {
            return null;
        }
        try {
            Object value = GET_VARIANT.invoke(null, entity);
            return value instanceof String string ? string : null;
        } catch (Throwable throwable) {
            return null;
        }
    }

    public static boolean isReborn(Entity entity) {
        String id = bossId(entity);
        if (id != null && !id.isBlank()) {
            return BOSS_ID.equals(id);
        }
        Component name = entity.getCustomName();
        return name != null && name.getString().toLowerCase(Locale.ROOT).contains(FALLBACK_NAME);
    }

    @Nullable
    public static Entity findAlive(ServerLevel level) {
        for (Entity entity : level.getAllEntities()) {
            if (entity.isAlive() && isReborn(entity)) {
                return entity;
            }
        }
        return null;
    }

    public static int variantTier(Entity entity) {
        String variant = variant(entity);
        if (variant == null) {
            return 0;
        }
        String value = variant.trim();
        if (value.isEmpty()) {
            return 1;
        }
        if (!value.startsWith("tier_")) {
            return 0;
        }
        try {
            return Integer.parseInt(value.substring("tier_".length()));
        } catch (NumberFormatException exception) {
            return 0;
        }
    }

    private RebornBossBridge() {
    }
}
