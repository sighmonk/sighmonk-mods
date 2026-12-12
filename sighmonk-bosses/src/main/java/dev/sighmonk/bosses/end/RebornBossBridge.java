package dev.sighmonk.bosses.end;

import dev.sighmonk.bosses.SighmonkBosses;

import java.lang.reflect.Method;
import java.util.Locale;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import org.jetbrains.annotations.Nullable;

public final class RebornBossBridge {
    public static final String BOSS_ID = "sighmonk_bosseser_dragon_reborn";
    private static final String API_CLASS = "com.fiw.fiw_bosses.api.FiwBossesAPI";
    private static final String FALLBACK_NAME = "ender dragon reborn";
    private static final Method GET_BOSS_ID = lookup("getBossId");
    private static final Method GET_VARIANT = lookup("getVariant");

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
