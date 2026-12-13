package dev.sighmonk.bosses.end;

import dev.sighmonk.bosses.SighmonkBosses;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.Locale;
import java.util.UUID;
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
    private static final double FIGHT_START_RADIUS = 96.0D;
    private static final Method GET_BOSS_ID = lookup("getBossId");
    private static final Method GET_VARIANT = lookup("getVariant");
    private static final Field BOSS_BAR = lookupBar();
    private static final Method IS_ACTIVE = lookupOnBoss("isActive");
    private static final Method REGISTER_MINION = lookupOnBoss("registerMinion", UUID.class);
    private static final Method SET_DAMAGE_REDUCTION = lookupOnBoss("setDamageReduction", float.class);

    @Nullable
    private static Method lookup(String name) {
        try {
            return Class.forName(API_CLASS).getMethod(name, Entity.class);
        } catch (Throwable throwable) {
            SighmonkBosses.LOGGER.info("Fiw Bosses API is unavailable ({}); falling back to the custom name", name);
            return null;
        }
    }

    @Nullable
    private static Method lookupOnBoss(String name, Class<?>... parameters) {
        try {
            return Class.forName(BOSS_CLASS).getMethod(name, parameters);
        } catch (Throwable throwable) {
            SighmonkBosses.LOGGER.info("Fiw Bosses boss method {} is unavailable", name);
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
        return isRebornName(entity.getCustomName());
    }

    /**
     * Whether a bar or display name belongs to the reborn dragon. The client uses this to hide the
     * plain Fiw Bosses bar so only the custom phase bar is drawn; the name never changes with the
     * tier suffix, so the substring match holds for every variant.
     */
    public static boolean isRebornName(@Nullable Component name) {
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

    /**
     * Whether Fiw Bosses considers the boss awake. The ritual starts the fight through the same
     * interaction a player uses, so the phase machine waits for this before it takes over.
     */
    public static boolean isActive(Entity entity) {
        if (IS_ACTIVE == null) {
            return true;
        }
        try {
            return Boolean.TRUE.equals(IS_ACTIVE.invoke(entity));
        } catch (Throwable throwable) {
            return true;
        }
    }

    /** Lets Fiw Bosses treat a summoned mob as part of the boss group, so it is not hit by the dragon. */
    public static void registerMinion(Entity boss, UUID minion) {
        if (REGISTER_MINION == null) {
            return;
        }
        try {
            REGISTER_MINION.invoke(boss, minion);
        } catch (Throwable throwable) {
            SighmonkBosses.LOGGER.debug("Fiw Bosses could not register minion {}", minion);
        }
    }

    /** Used by the summoner shield; 0.0 clears it. */
    public static void setDamageReduction(Entity boss, float reduction) {
        if (SET_DAMAGE_REDUCTION == null) {
            return;
        }
        try {
            SET_DAMAGE_REDUCTION.invoke(boss, reduction);
        } catch (Throwable throwable) {
            SighmonkBosses.LOGGER.debug("Fiw Bosses could not set the damage reduction");
        }
    }

    private RebornBossBridge() {
    }
}
