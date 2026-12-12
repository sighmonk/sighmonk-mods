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
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.boss.enderdragon.EndCrystal;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.dimension.end.EndDragonFight;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.SpikeFeature;
import net.minecraft.world.level.levelgen.feature.configurations.SpikeConfiguration;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;

public final class DragonRitual {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final String TOWER_TAG = "sighmonk_ritual_tower";
    /** Where vanilla spawns the dragon, and where the ritual beams converge before it forms. */
    private static final BlockPos SPAWN = new BlockPos(0, EndDragonFight.DRAGON_SPAWN_Y, 0);
    /** Vanilla {@code PREPARING_TO_SUMMON_PILLARS} length. */
    private static final int PREPARE_TICKS = 100;
    /** Vanilla {@code SUMMONING_PILLARS} interval between two spikes. */
    private static final int TOWER_INTERVAL = 40;
    /** Vanilla {@code SUMMONING_DRAGON} length before the dragon is created. */
    private static final int SUMMON_TICKS = 100;
    /** Vanilla clears a ten block radius around the spike before the pillar bursts. */
    private static final int PILLAR_RADIUS = 10;
    /** Vanilla {@code EnderDragon} death animation length and first explosion tick. */
    private static final int DEATH_TICKS = 200;
    private static final int DEATH_EXPLOSIONS = 180;
    /** Vanilla raises the dying dragon by 0.1 blocks per tick. */
    private static final double DEATH_RISE = 0.1D;
    private static final int DRAGON_DEATH_EVENT = 1028;
    private static final double REWARD_RADIUS = 64.0D;
    private static final int DRAGON_GROWL_EVENT = 3001;
    private static final ResourceLocation RESPAWN_ADVANCEMENT =
            ResourceLocation.withDefaultNamespace("end/respawn_dragon");
    private static final String RESPAWN_CRITERION = "summoned_dragon";
    private static final AABB ARENA = new AABB(-128.0D, -64.0D, -128.0D, 128.0D, 320.0D, 128.0D);

    private static String lastObservation = "";
    @Nullable
    private static DeathSequence deathSequence;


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
            say(level, player, "message.sighmonk_bosses.crystal_not_pedestal");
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
        if (deathSequence != null) {
            LOGGER.info("Dragon ritual: refusing to start, the previous boss is still dying");
            broadcast(level, "message.sighmonk_bosses.ritual_running");
            return;
        }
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
        BlockPos center = SPAWN;
        data.beginRitual(observation.portalY, data.getTier(), portalBlocks, observation.anchored);
        // Vanilla START: every crystal points its beam at the spawn point above the island.
        pointBeams(level, observation.anchored, center);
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
        if (deathSequence != null) {
            tickDeathSequence(level, data);
            return;
        }
        if (!data.isActive()) {
            return;
        }

        for (BlockPos pos : data.getCrystalBlocks()) {
            if (!(level.getBlockState(pos).getBlock() instanceof DragonCrystalBlock)) {
                abort(level, data, "message.sighmonk_bosses.crystal_broken");
                return;
            }
        }

        switch (data.getStage()) {
            case DragonRitualData.STAGE_PREPARE -> tickPrepare(level, data);
            case DragonRitualData.STAGE_PILLARS -> tickPillars(level, data);
            case DragonRitualData.STAGE_SUMMON -> tickSummon(level, data);
            default -> data.clearRitual();
        }
    }

    /** Vanilla {@code PREPARING_TO_SUMMON_PILLARS}: five seconds of growls before the towers go up. */
    private static void tickPrepare(ServerLevel level, DragonRitualData data) {
        int ticks = data.getTicks();
        if (ticks == 0 || ticks == 50 || ticks == 51 || ticks == 52 || ticks >= 95) {
            level.levelEvent(DRAGON_GROWL_EVENT, SPAWN, 0);
        }
        data.setTicks(ticks + 1);
        if (ticks + 1 >= PREPARE_TICKS) {
            data.setStage(DragonRitualData.STAGE_PILLARS);
            data.setTicks(0);
            data.setTowersSpawned(0);
            LOGGER.info("Dragon ritual: preparing finished, raising the towers");
        }
    }

    /**
     * Vanilla {@code SUMMONING_PILLARS}: every two seconds the anchor beams swing to the next spike,
     * then that spike bursts and is rebuilt with its crystal on top. Vanilla does the two steps on
     * the first and the last tick of the interval, which is what keeps the burst and the crystal in
     * that order.
     */
    private static void tickPillars(ServerLevel level, DragonRitualData data) {
        List<SpikeFeature.EndSpike> spikes = SpikeFeature.getSpikesForLevel(level);
        int ticks = data.getTicks();
        int index = ticks / TOWER_INTERVAL;
        boolean aim = ticks % TOWER_INTERVAL == 0;
        boolean burst = ticks % TOWER_INTERVAL == TOWER_INTERVAL - 1;

        if ((aim || burst) && index < spikes.size()) {
            SpikeFeature.EndSpike spike = spikes.get(index);
            if (aim) {
                pointBeams(level, data.getCrystalBlocks(), RitualAnchors.towerTop(spike));
                data.setTowersSpawned(index + 1);
                LOGGER.info("Dragon ritual: anchors aim at tower {}/{} at {},{}", index + 1, spikes.size(),
                        spike.getCenterX(), spike.getCenterZ());
            } else {
                burstPillar(level, spike);
                LOGGER.info("Dragon ritual: tower {}/{} burst and its crystal appeared", index + 1,
                        spikes.size());
            }
        } else if (aim) {
            data.setStage(DragonRitualData.STAGE_SUMMON);
            data.setTicks(0);
            LOGGER.info("Dragon ritual: all towers standing, the beams turn to the spawn point");
            return;
        }

        data.setTicks(ticks + 1);
    }

    /** Vanilla {@code SUMMONING_DRAGON}: the beams converge, then the boss forms where they meet. */
    private static void tickSummon(ServerLevel level, DragonRitualData data) {
        int ticks = data.getTicks();
        if (ticks == 0) {
            pointBeams(level, data.getCrystalBlocks(), SPAWN);
        }
        if (ticks < 5 || ticks >= 80) {
            level.levelEvent(DRAGON_GROWL_EVENT, SPAWN, 0);
        }
        if (ticks >= SUMMON_TICKS) {
            formDragon(level, data);
            return;
        }
        data.setTicks(ticks + 1);
    }

    private static void formDragon(ServerLevel level, DragonRitualData data) {
        Entity boss = spawnBoss(level, data, SPAWN);
        if (boss == null) {
            abort(level, data, "message.sighmonk_bosses.ritual_failed");
            return;
        }

        if (level.getDragonFight() != null) {
            level.getDragonFight().resetSpikeCrystals();
        }
        grantRespawnAdvancement(level, SPAWN);
        removeCustomCrystals(level, data);
        data.clearRitual();
        broadcast(level, "message.sighmonk_bosses.ritual_complete");
        RebornBossBridge.attachDragonBar(boss);
        RebornBossBridge.startFight(level, boss);
        LOGGER.info("Dragon ritual: the Ender Dragon Reborn formed at {} and the fight started",
                SPAWN.toShortString());
    }

    /**
     * The vanilla pillar burst: clear the block cube around the spike, explode, then let the vanilla
     * end spike feature rebuild the pillar and place its invulnerable crystal.
     */
    private static void burstPillar(ServerLevel level, SpikeFeature.EndSpike spike) {
        // The feature writes into the spike chunk directly, so it has to be a loaded full chunk.
        level.getChunkAt(new BlockPos(spike.getCenterX(), spike.getHeight(), spike.getCenterZ()));
        for (EndCrystal existing : level.getEntitiesOfClass(EndCrystal.class, spike.getTopBoundingBox())) {
            existing.discard();
        }
        for (BlockPos pos : BlockPos.betweenClosed(
                new BlockPos(spike.getCenterX() - PILLAR_RADIUS, spike.getHeight() - PILLAR_RADIUS,
                        spike.getCenterZ() - PILLAR_RADIUS),
                new BlockPos(spike.getCenterX() + PILLAR_RADIUS, spike.getHeight() + PILLAR_RADIUS,
                        spike.getCenterZ() + PILLAR_RADIUS))) {
            level.removeBlock(pos, false);
        }
        level.explode(null, spike.getCenterX() + 0.5D, spike.getHeight(), spike.getCenterZ() + 0.5D, 5.0F,
                Level.ExplosionInteraction.BLOCK);
        Feature.END_SPIKE.place(new SpikeConfiguration(true, List.of(spike), SPAWN), level,
                level.getChunkSource().getGenerator(), RandomSource.create(),
                new BlockPos(spike.getCenterX(), 45, spike.getCenterZ()));
        for (EndCrystal crystal : level.getEntitiesOfClass(EndCrystal.class, spike.getTopBoundingBox())) {
            crystal.addTag(TOWER_TAG);
        }
    }

    @Nullable
    private static Entity spawnBoss(ServerLevel level, DragonRitualData data, BlockPos spawn) {
        int tier = data.getTier();
        String variant = tier > 1 ? " variant tier_" + tier : "";
        MinecraftServer server = level.getServer();
        String command = "execute in minecraft:the_end run boss spawn "
                + RebornBossBridge.BOSS_ID + variant + " 0 " + spawn.getY() + " 0";
        server.getCommands().performPrefixedCommand(
                server.createCommandSourceStack().withPermission(4).withSuppressedOutput(), command);

        Entity boss = RebornBossBridge.findAlive(level);
        if (boss == null) {
            LOGGER.warn("Dragon ritual: the boss command produced no entity for {} at {}",
                    RebornBossBridge.BOSS_ID, spawn.toShortString());
        }
        return boss;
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
        pointBeams(level, data.getCrystalBlocks(), null);
        removeTaggedCrystals(level, TOWER_TAG);
        reopenPortal(level, data);
        data.clearRitual();
        lastObservation = "";
        broadcast(level, messageKey);
        LOGGER.info("Dragon ritual: aborted, {}", messageKey);
    }

    public static void onBossDeath(ServerLevel level, Entity boss) {
        DragonRitualData data = DragonRitualData.get(level);
        pointBeams(level, data.getCrystalBlocks(), null);

        int tier = RebornBossBridge.variantTier(boss);
        if (tier <= 0) {
            tier = data.getActiveTier();
        }
        if (deathSequence != null) {
            return;
        }
        deathSequence = new DeathSequence(level.getGameTime(), boss.position(), tier);
        level.globalLevelEvent(DRAGON_DEATH_EVENT, boss.blockPosition(), 0);
        LOGGER.info("Dragon ritual: the Ender Dragon Reborn died, playing the death sequence at {}",
                boss.blockPosition().toShortString());
    }

    /**
     * Vanilla {@code EnderDragon.tickDeath} without the model: the custom boss is removed by its own
     * death, so the climb, the explosion burst at the end and the reopened portal are drawn from the
     * death position instead of from a rising entity. Same length, same timing, same events.
     */
    private static void tickDeathSequence(ServerLevel level, DragonRitualData data) {
        int ticks = (int) (level.getGameTime() - deathSequence.startTick);
        if (ticks <= DEATH_TICKS) {
            Vec3 origin = deathSequence.origin;
            double y = origin.y + DEATH_RISE * ticks;
            RandomSource random = level.random;
            level.sendParticles(ParticleTypes.END_ROD, origin.x, y, origin.z, 4, 0.4D, 0.4D, 0.4D, 0.02D);
            if (ticks >= DEATH_EXPLOSIONS) {
                level.sendParticles(ParticleTypes.EXPLOSION_EMITTER,
                        origin.x + (random.nextDouble() - 0.5D) * 8.0D,
                        y + 2.0D + (random.nextDouble() - 0.5D) * 4.0D,
                        origin.z + (random.nextDouble() - 0.5D) * 8.0D, 1, 0.0D, 0.0D, 0.0D, 0.0D);
            }
        }
        if (ticks < DEATH_TICKS) {
            return;
        }

        int tier = deathSequence.tier;
        deathSequence = null;
        if (data.hasClosedPortal()) {
            reopenPortal(level, data);
        }
        removeTaggedCrystals(level, TOWER_TAG);
        data.setTier(Math.min(tier + 1, DragonRitualData.MAX_TIER));
        data.clearRitual();
        broadcast(level, "message.sighmonk_bosses.boss_defeated");
        LOGGER.info("Dragon ritual: the death sequence finished, the exit portal reopened, the next ritual"
                + " will use tier {}", data.getTier());
    }

    public static void onLevelLoaded(ServerLevel level) {
        DragonRitualData data = DragonRitualData.get(level);
        lastObservation = "";
        deathSequence = null;
        if (!data.hasClosedPortal() && !data.isActive()) {
            return;
        }

        if (RebornBossBridge.findAlive(level) != null) {
            if (data.isActive()) {
                pointBeams(level, data.getCrystalBlocks(), null);
                data.clearRitual();
            }
            return;
        }

        LOGGER.info("Dragon ritual: a ritual portal was left closed without a reborn boss, reopening it");
        pointBeams(level, data.getCrystalBlocks(), null);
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

    /** Points every anchor crystal at a block, or turns the beams off when the target is null. */
    private static void pointBeams(ServerLevel level, List<BlockPos> crystals, @Nullable BlockPos target) {
        for (BlockPos pos : crystals) {
            if (level.getBlockEntity(pos) instanceof DragonCrystalBlockEntity crystal) {
                crystal.setBeamTarget(target);
            }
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

    private record DeathSequence(long startTick, Vec3 origin, int tier) {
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

