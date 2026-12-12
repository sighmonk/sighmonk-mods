package dev.sighmonk.bosses.end;

import com.mojang.logging.LogUtils;
import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.ChatFormatting;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.boss.enderdragon.EndCrystal;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.feature.SpikeFeature;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;

public final class DragonRitual {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final String BEAM_TAG = "sighmonk_ritual_beam";
    private static final String TOWER_TAG = "sighmonk_ritual_tower";
    private static final int PREPARE_TICKS = 100;
    private static final int TOWER_INTERVAL = 40;
    private static final double REWARD_RADIUS = 64.0D;
    private static final int DRAGON_GROWL_EVENT = 3001;
    private static final ResourceLocation RESPAWN_ADVANCEMENT =
            ResourceLocation.withDefaultNamespace("end/respawn_dragon");
    private static final String RESPAWN_CRITERION = "summoned_dragon";
    private static final AABB ARENA = new AABB(-128.0D, -64.0D, -128.0D, 128.0D, 320.0D, 128.0D);

    private static String lastObservation = "";

    public static void handlePlacement(ServerLevel level, ServerPlayer player, BlockPos pos) {
        if (!(level.getBlockState(pos).getBlock() instanceof DragonCrystalBlock crystal)) {
            LOGGER.info("Dragon ritual: the crystal at {} is already gone, ignoring the placement", pos.toShortString());
            return;
        }

        DragonRitualData data = DragonRitualData.get(level);
        Observation observation = observe(level);
        lastObservation = observation.signature();
        LOGGER.info("Dragon ritual: {} crystal placed at {}, {}", crystal.color().id(), pos.toShortString(),
                observation.describe());

        if (data.isActive()) {
            say(level, player, "message.sighmonk_bosses.ritual_running");
            return;
        }
        if (!observation.portalFound) {
            say(level, player, "message.sighmonk_bosses.portal_missing");
            return;
        }
        if (!RitualAnchors.inRange(pos, observation.portalY)) {
            say(level, player, "message.sighmonk_bosses.crystal_not_anchor");
            return;
        }
        if (RitualAnchors.slotFor(RitualAnchors.pedestalSlots(level, observation.portalY), pos) == null) {
            say(level, player, "message.sighmonk_end.crystal_not_pedestal");
            return;
        }

        evaluate(level, data, observation, player);
    }

    /**
     * Re-reads the anchors around the exit portal once a second. The place event is the fast path,
     * this is the safety net: a missed or swallowed placement event can no longer silence the ritual.
     */
    public static void poll(ServerLevel level) {
        DragonRitualData data = DragonRitualData.get(level);
        if (data.isActive()) {
            return;
        }

        Observation observation = observe(level);
        if (observation.crystals.isEmpty()) {
            lastObservation = "";
            return;
        }
        String signature = observation.signature();
        if (signature.equals(lastObservation)) {
            return;
        }
        lastObservation = signature;
        LOGGER.info("Dragon ritual: anchor scan, {}", observation.describe());
        evaluate(level, data, observation, nearestPlayer(level, observation));
    }

    private static void evaluate(ServerLevel level, DragonRitualData data, Observation observation,
            @Nullable ServerPlayer player) {
        if (!observation.portalFound) {
            say(level, player, "message.sighmonk_bosses.portal_missing");
            return;
        }

        int anchored = observation.anchored.size();
        boolean everyColour = observation.colours.size() == DragonCrystalColor.values().length;
        if (anchored == DragonCrystalColor.values().length && everyColour) {
            if (RebornBossBridge.findAlive(level) != null) {
                say(level, player, "message.sighmonk_bosses.boss_alive");
                return;
            }
            start(level, data, observation);
            return;
        }

        if (observation.crystals.size() >= DragonCrystalColor.values().length) {
            if (observation.anchored.size() == DragonCrystalColor.values().length) {
                say(level, player, "message.sighmonk_bosses.crystal_duplicate_colour");
            } else {
                say(level, player, "message.sighmonk_bosses.crystal_wrong_place");
            }
            return;
        }

        Set<DragonCrystalColor> missing = EnumSet.allOf(DragonCrystalColor.class);
        missing.removeAll(observation.colours);
        say(level, player, "message.sighmonk_bosses.crystal_progress", anchored, colorList(missing));
    }

    private static void start(ServerLevel level, DragonRitualData data, Observation observation) {
        if (level.getDragonFight() == null || !level.getDragonFight().hasPreviouslyKilledDragon()) {
            LOGGER.info("Dragon ritual: refusing to start, the first dragon is still alive");
            broadcast(level, "message.sighmonk_bosses.dragon_not_defeated");
            return;
        }

        List<BlockPos> portalBlocks = RitualAnchors.portalBlocks(level, observation.portalY);
        if (portalBlocks.isEmpty()) {
            LOGGER.warn("Dragon ritual: refusing to start, no exit portal blocks found at y={}",
                    observation.portalY);
            broadcast(level, "message.sighmonk_bosses.portal_missing");
            return;
        }

        for (BlockPos pos : portalBlocks) {
            level.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
        }
        BlockPos center = new BlockPos(0, observation.portalY, 0);
        data.beginRitual(observation.portalY, data.getTier(), portalBlocks, observation.anchored);
        spawnBeamCrystals(level, observation.anchored, center);
        broadcast(level, "message.sighmonk_bosses.ritual_started");
        LOGGER.info("Dragon ritual: started at portal y={} with tier {}, {} anchors {}",
                observation.portalY, data.getTier(), observation.anchored.size(), observation.anchored);
        logAnchors(level, observation);
    }

    /** One line per chosen anchor: where the crystal sits, its colour and the pedestal slot it claims. */
    private static void logAnchors(ServerLevel level, Observation observation) {
        List<BlockPos> pedestals = RitualAnchors.pedestalSlots(level, observation.portalY);
        for (BlockPos anchor : observation.anchored) {
            DragonCrystalColor colour = observation.crystals.get(anchor);
            BlockPos slot = RitualAnchors.slotFor(pedestals, anchor);
            LOGGER.info("Dragon ritual: anchor {} holds the {} crystal, pedestal slot {}",
                    anchor.toShortString(), colour == null ? "unknown" : colour.id(),
                    slot == null ? "unknown" : slot.toShortString());
        }
    }

    private static Observation observe(ServerLevel level) {
        int portalY = RitualAnchors.findPortalY(level);
        if (portalY == Integer.MIN_VALUE) {
            return new Observation(false, Integer.MIN_VALUE, Map.of(), List.of(),
                    EnumSet.noneOf(DragonCrystalColor.class));
        }

        Map<BlockPos, DragonCrystalColor> crystals = new LinkedHashMap<>();
        for (BlockPos pos : RitualAnchors.ritualBox(portalY)) {
            if (!(level.getBlockState(pos).getBlock() instanceof DragonCrystalBlock crystal)) {
                continue;
            }
            if (RitualAnchors.inRange(pos, portalY)) {
                crystals.put(pos.immutable(), crystal.color());
            }
        }

        List<BlockPos> pedestals = RitualAnchors.pedestalSlots(level, portalY);
        List<BlockPos> anchored = new ArrayList<>(crystals.size());
        List<BlockPos> claimed = new ArrayList<>(pedestals.size());
        Set<DragonCrystalColor> colours = EnumSet.noneOf(DragonCrystalColor.class);
        for (Map.Entry<BlockPos, DragonCrystalColor> entry : crystals.entrySet()) {
            BlockPos slot = RitualAnchors.slotFor(pedestals, entry.getKey());
            if (slot == null || claimed.contains(slot)) {
                continue;
            }
            claimed.add(slot);
            anchored.add(entry.getKey());
            colours.add(entry.getValue());
        }
        return new Observation(true, portalY, Collections.unmodifiableMap(new LinkedHashMap<>(crystals)),
                List.copyOf(anchored), colours);
    }

    @Nullable
    private static ServerPlayer nearestPlayer(ServerLevel level, Observation observation) {
        Vec3 center = new Vec3(0.5D, observation.portalY, 0.5D);
        ServerPlayer nearest = null;
        double best = Double.MAX_VALUE;
        for (ServerPlayer player : level.players()) {
            double distance = player.distanceToSqr(center);
            if (distance < best) {
                best = distance;
                nearest = player;
            }
        }
        return nearest;
    }

    public static void tick(ServerLevel level, DragonRitualData data) {
        for (BlockPos pos : data.getCrystalBlocks()) {
            if (!(level.getBlockState(pos).getBlock() instanceof DragonCrystalBlock)) {
                abort(level, data, "message.sighmonk_bosses.crystal_broken");
                return;
            }
        }

        switch (data.getStage()) {
            case DragonRitualData.STAGE_PREPARE -> tickPrepare(level, data);
            case DragonRitualData.STAGE_TOWERS -> tickTowers(level, data);
            case DragonRitualData.STAGE_SUMMON -> summon(level, data);
            default -> data.clearRitual();
        }
    }

    private static void tickPrepare(ServerLevel level, DragonRitualData data) {
        int ticks = data.getTicks();
        if (ticks % 10 == 0) {
            level.levelEvent(DRAGON_GROWL_EVENT, new BlockPos(0, data.getPortalY() + 1, 0), 0);
        }
        data.setTicks(ticks + 1);
        if (ticks + 1 >= PREPARE_TICKS) {
            data.setStage(DragonRitualData.STAGE_TOWERS);
            data.setTicks(0);
            data.setTowersSpawned(0);
            LOGGER.info("Dragon ritual: preparing finished, restoring the towers");
        }
    }

    private static void tickTowers(ServerLevel level, DragonRitualData data) {
        List<SpikeFeature.EndSpike> spikes = SpikeFeature.getSpikesForLevel(level);
        int ticks = data.getTicks();

        if (ticks % TOWER_INTERVAL == 0) {
            int index = ticks / TOWER_INTERVAL;
            if (index < spikes.size()) {
                BlockPos top = RitualAnchors.towerTop(spikes.get(index));
                setBeamTargets(level, top);
                spawnTowerCrystal(level, top);
                data.setTowersSpawned(index + 1);
                LOGGER.info("Dragon ritual: restored tower {}/{}", index + 1, spikes.size());
            }
        }

        int next = ticks + 1;
        if (next >= spikes.size() * TOWER_INTERVAL) {
            data.setStage(DragonRitualData.STAGE_SUMMON);
            data.setTicks(0);
        } else {
            data.setTicks(next);
        }
    }

    private static void summon(ServerLevel level, DragonRitualData data) {
        BlockPos spawn = new BlockPos(0, Math.max(data.getPortalY() + 25, 100), 0);
        setBeamTargets(level, spawn);
        level.levelEvent(DRAGON_GROWL_EVENT, spawn, 0);

        if (!spawnBoss(level, data, spawn)) {
            abort(level, data, "message.sighmonk_bosses.ritual_failed");
            return;
        }

        grantRespawnAdvancement(level, spawn);
        removeCustomCrystals(level, data);
        removeTaggedCrystals(level, BEAM_TAG);
        data.clearRitual();
        broadcast(level, "message.sighmonk_bosses.ritual_complete");
        LOGGER.info("Dragon ritual: the Ender Dragon Reborn answered the ritual at {}", spawn.toShortString());
    }

    private static boolean spawnBoss(ServerLevel level, DragonRitualData data, BlockPos spawn) {
        int tier = data.getTier();
        String variant = tier > 1 ? " variant tier_" + tier : "";
        MinecraftServer server = level.getServer();
        String command = "execute in minecraft:the_end run boss spawn "
                + RebornBossBridge.BOSS_ID + variant + " 0 " + spawn.getY() + " 0";
        server.getCommands().performPrefixedCommand(
                server.createCommandSourceStack().withPermission(4).withSuppressedOutput(), command);

        if (RebornBossBridge.findAlive(level) == null) {
            LOGGER.warn("Dragon ritual: the boss command produced no entity for {} at {}",
                    RebornBossBridge.BOSS_ID, spawn.toShortString());
            return false;
        }
        return true;
    }

    private static void grantRespawnAdvancement(ServerLevel level, BlockPos spawn) {
        AdvancementHolder advancement = level.getServer().getAdvancements().get(RESPAWN_ADVANCEMENT);
        if (advancement == null) {
            return;
        }
        Vec3 center = Vec3.atCenterOf(spawn);
        double radiusSq = REWARD_RADIUS * REWARD_RADIUS;
        for (ServerPlayer player : level.players()) {
            if (player.distanceToSqr(center) > radiusSq) {
                continue;
            }
            if (!player.getAdvancements().getOrStartProgress(advancement).isDone()) {
                player.getAdvancements().award(advancement, RESPAWN_CRITERION);
            }
        }
    }

    public static void abort(ServerLevel level, DragonRitualData data, String messageKey) {
        if (!data.isActive()) {
            return;
        }
        removeTaggedCrystals(level, BEAM_TAG);
        removeTaggedCrystals(level, TOWER_TAG);
        reopenPortal(level, data);
        data.clearRitual();
        lastObservation = "";
        broadcast(level, messageKey);
        LOGGER.info("Dragon ritual: aborted, {}", messageKey);
    }

    public static void onBossDeath(ServerLevel level, Entity boss) {
        DragonRitualData data = DragonRitualData.get(level);
        if (data.hasClosedPortal()) {
            reopenPortal(level, data);
        }
        removeTaggedCrystals(level, BEAM_TAG);

        int current = RebornBossBridge.variantTier(boss);
        if (current <= 0) {
            current = data.getActiveTier();
        }
        data.setTier(Math.min(current + 1, DragonRitualData.MAX_TIER));
        data.clearRitual();
        LOGGER.info("Dragon ritual: the Ender Dragon Reborn died, the next ritual will use tier {}",
                data.getTier());
    }

    public static void onLevelLoaded(ServerLevel level) {
        DragonRitualData data = DragonRitualData.get(level);
        lastObservation = "";
        if (!data.hasClosedPortal() && !data.isActive()) {
            return;
        }

        if (RebornBossBridge.findAlive(level) != null) {
            if (data.isActive()) {
                removeTaggedCrystals(level, BEAM_TAG);
                data.clearRitual();
            }
            return;
        }

        LOGGER.info("Dragon ritual: a ritual portal was left closed without a reborn boss, reopening it");
        removeTaggedCrystals(level, BEAM_TAG);
        removeTaggedCrystals(level, TOWER_TAG);
        reopenPortal(level, data);
        data.clearRitual();
    }

    private static void reopenPortal(ServerLevel level, DragonRitualData data) {
        for (BlockPos pos : data.getPortalBlocks()) {
            level.setBlockAndUpdate(pos, Blocks.END_PORTAL.defaultBlockState());
        }
        data.clearPortal();
    }

    private static void removeCustomCrystals(ServerLevel level, DragonRitualData data) {
        for (BlockPos pos : data.getCrystalBlocks()) {
            if (level.getBlockState(pos).getBlock() instanceof DragonCrystalBlock) {
                level.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
            }
        }
    }

    private static void spawnBeamCrystals(ServerLevel level, List<BlockPos> anchors, BlockPos target) {
        for (BlockPos anchor : anchors) {
            EndCrystal crystal = new EndCrystal(level, anchor.getX() + 0.5D, anchor.getY() + 1.0D,
                    anchor.getZ() + 0.5D);
            crystal.setShowBottom(false);
            crystal.setInvulnerable(true);
            crystal.setBeamTarget(target);
            crystal.addTag(BEAM_TAG);
            level.addFreshEntity(crystal);
        }
    }

    private static void spawnTowerCrystal(ServerLevel level, BlockPos top) {
        for (EndCrystal existing : level.getEntitiesOfClass(EndCrystal.class, new AABB(top).inflate(1.0D))) {
            existing.discard();
        }
        EndCrystal crystal = new EndCrystal(level, top.getX() + 0.5D, top.getY(), top.getZ() + 0.5D);
        crystal.addTag(TOWER_TAG);
        level.addFreshEntity(crystal);
    }

    private static void setBeamTargets(ServerLevel level, BlockPos target) {
        for (EndCrystal crystal : taggedCrystals(level, BEAM_TAG)) {
            crystal.setBeamTarget(target);
        }
    }

    private static List<EndCrystal> taggedCrystals(ServerLevel level, String tag) {
        return level.getEntitiesOfClass(EndCrystal.class, ARENA, crystal -> crystal.getTags().contains(tag));
    }

    private static void removeTaggedCrystals(ServerLevel level, String tag) {
        for (EndCrystal crystal : taggedCrystals(level, tag)) {
            crystal.discard();
        }
    }

    private static Component colorList(Set<DragonCrystalColor> colors) {
        MutableComponent result = Component.empty();
        boolean first = true;
        for (DragonCrystalColor color : colors) {
            if (!first) {
                result.append(Component.literal(", "));
            }
            result.append(Component.translatable("message.sighmonk_bosses.color." + color.id()));
            first = false;
        }
        return result;
    }

    private static Component message(String key, Object... args) {
        return Component.translatable(key, args).withStyle(ChatFormatting.GRAY);
    }

    private static void say(ServerLevel level, @Nullable ServerPlayer player, String key, Object... args) {
        LOGGER.info("Dragon ritual: {} ({})", key, player == null ? "no player nearby" : player.getGameProfile().getName());
        if (player != null) {
            player.sendSystemMessage(message(key, args));
            return;
        }
        Component message = message(key, args);
        for (ServerPlayer other : level.players()) {
            other.sendSystemMessage(message);
        }
    }

    private static void broadcast(ServerLevel level, String key) {
        Component message = message(key);
        for (ServerPlayer player : level.players()) {
            player.sendSystemMessage(message);
        }
    }

    private static final class Observation {
        private final boolean portalFound;
        private final int portalY;
        private final Map<BlockPos, DragonCrystalColor> crystals;
        private final List<BlockPos> anchored;
        private final Set<DragonCrystalColor> colours;

        private Observation(boolean portalFound, int portalY, Map<BlockPos, DragonCrystalColor> crystals,
                List<BlockPos> anchored, Set<DragonCrystalColor> colours) {
            this.portalFound = portalFound;
            this.portalY = portalY;
            this.crystals = crystals;
            this.anchored = anchored;
            this.colours = colours;
        }

        private String signature() {
            if (!portalFound) {
                return "no-portal";
            }
            StringBuilder builder = new StringBuilder("y=").append(portalY);
            for (Map.Entry<BlockPos, DragonCrystalColor> entry : crystals.entrySet()) {
                builder.append(' ').append(entry.getValue().id()).append('@')
                        .append(entry.getKey().toShortString());
            }
            return builder.toString();
        }

        private String describe() {
            if (!portalFound) {
                return "no exit portal at the centre of the End";
            }
            StringBuilder builder = new StringBuilder("portal y=").append(portalY)
                    .append(", ").append(crystals.size()).append("/4 crystals in range")
                    .append(", ").append(anchored.size()).append(" on an anchor");
            if (!crystals.isEmpty()) {
                builder.append(", found ");
                for (Map.Entry<BlockPos, DragonCrystalColor> entry : crystals.entrySet()) {
                    builder.append(entry.getValue().id()).append('@')
                            .append(entry.getKey().toShortString()).append(' ');
                }
            }
            return builder.toString();
        }
    }

    private DragonRitual() {
    }
}

