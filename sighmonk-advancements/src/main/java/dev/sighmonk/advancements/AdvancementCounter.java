package dev.sighmonk.advancements;

import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.advancements.AdvancementProgress;
import net.minecraft.advancements.DisplayInfo;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.ServerStatsCounter;
import net.minecraft.stats.Stat;
import net.minecraft.stats.Stats;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.player.AdvancementEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import org.jetbrains.annotations.Nullable;

/**
 * Counts the displayed advancements a player has earned and mirrors the total into the
 * {@code sighmonk_advancements:advancements} stat, which the pack's {@code heracles:stat} tasks read.
 *
 * <p>Recipe advancements are ignored so the counter follows what the advancement screen shows.
 * The count itself lives in the player's persistent data, so a missed event cannot lose progress:
 * a recount on login and every {@value #RECOUNT_INTERVAL_TICKS} ticks only ever raises the stored
 * value. Publishing writes the stat and then awards it with a delta of zero, because Heracles
 * re-reads the stat from its {@code ServerPlayer#awardStat} mixin, not from a direct write.
 */
public final class AdvancementCounter {
    static final String KEY = "sighmonk_advancements";
    static final String BUFFER_KEY = "sighmonk_adv_buffer";
    static final String INIT_KEY = "sighmonk_adv_init";
    static final String CLAIMED_KEY = "sighmonk_adv_claimed";
    static final int CYCLE_SIZE = 25;
    static final int PUBLISH_INTERVAL_TICKS = 200;
    static final int RECOUNT_INTERVAL_TICKS = 1200;

    private static int ticks;
    private static boolean warnedPublish;

    private AdvancementCounter() {
    }

    @SubscribeEvent
    public static void onAdvancementEarned(AdvancementEvent.AdvancementEarnEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        if (!counts(event.getAdvancement())) {
            return;
        }

        seed(player);
        var data = player.getPersistentData();
        data.putInt(KEY, stored(data.getInt(KEY)) + 1);
        data.putInt(BUFFER_KEY, stored(data.getInt(BUFFER_KEY)) + 1);
        publish(player);
    }

    @SubscribeEvent
    public static void onPlayerLoggedIn(PlayerEvent.PlayerLoggedInEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        resync(player);
        publish(player);
    }

    @SubscribeEvent
    public static void onServerStarted(ServerStartedEvent event) {
        ticks = 0;
        warnedPublish = false;
    }

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        ticks++;
        if (ticks % PUBLISH_INTERVAL_TICKS != 0) {
            return;
        }

        boolean recount = ticks % RECOUNT_INTERVAL_TICKS == 0;
        MinecraftServer server = event.getServer();
        if (server == null) {
            return;
        }
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            if (recount) {
                resync(player);
            }
            publish(player);
        }
    }

    /** Writes the stored total into the stat, then pokes Heracles by awarding it with no delta. */
    static void publish(ServerPlayer player) {
        int count = stored(player.getPersistentData().getInt(KEY));
        publishStat(player, ModStats.ADVANCEMENTS.get(), count);
        publishStat(player, ModStats.CYCLE.get(), cycle(player));
    }

    /**
     * Advancements in the current cycle, capped at {@value #CYCLE_SIZE} so the repeatable card reads
     * {@code n / 25} and never runs past the target. The uncapped remainder lives in
     * {@link #BUFFER_KEY}, so earning past 25 before claiming keeps the excess for the next cycle.
     */
    static int cycle(ServerPlayer player) {
        seed(player);
        return Math.min(CYCLE_SIZE, buffer(player));
    }

    private static int buffer(ServerPlayer player) {
        return stored(player.getPersistentData().getInt(BUFFER_KEY));
    }

    /**
     * Consumes one full block of {@value #CYCLE_SIZE} from the buffer and keeps the excess. Called
     * by the repeatable quest's claim command, and refuses unless a full block is available, so a
     * double click or a relog cannot double the reward.
     */
    public static boolean claimCycle(ServerPlayer player) {
        if (cycle(player) < CYCLE_SIZE) {
            return false;
        }
        var data = player.getPersistentData();
        data.putInt(BUFFER_KEY, Math.max(0, buffer(player) - CYCLE_SIZE));
        data.putInt(CLAIMED_KEY, claimedCycles(player) + 1);
        publish(player);
        return true;
    }

    private static int claimedCycles(ServerPlayer player) {
        return Math.max(0, player.getPersistentData().getInt(CLAIMED_KEY));
    }

    private static void publishStat(ServerPlayer player, @Nullable ResourceLocation id, int count) {
        if (id == null) {
            return;
        }
        Stat<ResourceLocation> stat = Stats.CUSTOM.get(id);
        ServerStatsCounter stats = player.getStats();
        try {
            if (stats.getValue(stat) != count) {
                stats.setValue(player, stat, count);
            }
            // Heracles listens on awardStat, so a zero delta is what actually refreshes the quests.
            player.awardStat(stat, 0);
        } catch (RuntimeException exception) {
            if (!warnedPublish) {
                warnedPublish = true;
                SighmonkAdvancements.LOGGER.warn("Could not publish the advancement stat {}", id, exception);
            }
        }
    }

    static void seed(ServerPlayer player) {
        var data = player.getPersistentData();
        if (!data.getBoolean(INIT_KEY)) {
            int counted = countEarned(player);
            data.putInt(KEY, counted);
            data.putInt(BUFFER_KEY, Math.max(0, counted - claimedCycles(player) * CYCLE_SIZE));
            data.putBoolean(INIT_KEY, true);
            return;
        }
        if (!data.contains(BUFFER_KEY)) {
            int unclaimed = stored(data.getInt(KEY)) - claimedCycles(player) * CYCLE_SIZE;
            data.putInt(BUFFER_KEY, Math.max(0, unclaimed));
        }
    }

    static void resync(ServerPlayer player) {
        seed(player);
        var data = player.getPersistentData();
        int storedTotal = stored(data.getInt(KEY));
        int counted = countEarned(player);
        if (counted > storedTotal) {
            data.putInt(KEY, counted);
            data.putInt(BUFFER_KEY, buffer(player) + counted - storedTotal);
        }
    }

    /** Number of displayed, non-recipe advancements the player has already earned. */
    static int countEarned(ServerPlayer player) {
        int count = 0;
        Iterable<AdvancementHolder> all = player.server.getAdvancements().getAllAdvancements();
        for (AdvancementHolder holder : all) {
            if (!counts(holder)) {
                continue;
            }
            AdvancementProgress progress = player.getAdvancements().getOrStartProgress(holder);
            if (progress.isDone()) {
                count++;
            }
        }
        return count;
    }

    /**
     * Whether an advancement is part of the visible tree. Recipe unlocks are excluded; a missing
     * display mapping is counted rather than dropped, because an inflated count is harmless while a
     * missing one stalls the quest forever.
     */
    static boolean counts(AdvancementHolder holder) {
        ResourceLocation id = holder.id();
        if (id.getPath().startsWith("recipes/")) {
            return false;
        }
        DisplayInfo display;
        try {
            display = holder.value().display().orElse(null);
        } catch (RuntimeException exception) {
            return true;
        }
        return display == null || !display.isHidden();
    }

    private static int stored(int value) {
        return Math.max(0, value);
    }
}
