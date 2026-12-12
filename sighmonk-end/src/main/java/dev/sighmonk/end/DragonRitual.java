package dev.sighmonk.end;

import com.mojang.logging.LogUtils;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.HashSet;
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

    public static void handlePlacement(ServerLevel level, ServerPlayer player, BlockPos pos) {
        if (!(level.getBlockState(pos).getBlock() instanceof DragonCrystalBlock)) {
            return;
        }

        DragonRitualData data = DragonRitualData.get(level);
        if (data.isActive()) {
            player.sendSystemMessage(message("message.sighmonk_end.ritual_running"));
            return;
        }

        int portalY = RitualAnchors.findPortalY(level);
        if (portalY == Integer.MIN_VALUE) {
            if (data.hasClosedPortal()) {
                player.sendSystemMessage(message("message.sighmonk_end.boss_alive"));
            }
            return;
        }

        List<BlockPos> anchors = RitualAnchors.anchors(portalY);
        Set<DragonCrystalColor> placed = placedColors(level, portalY);
        Map<BlockPos, DragonCrystalColor> anchored = anchorColors(level, anchors);

        if (!anchors.contains(pos)) {
            player.sendSystemMessage(message("message.sighmonk_end.crystal_not_anchor"));
            if (placed.size() == DragonCrystalColor.values().length && !allAnchorsFilled(anchored, anchors)) {
                player.sendSystemMessage(message("message.sighmonk_end.crystal_wrong_place"));
            }
            return;
        }

        if (placed.size() == DragonCrystalColor.values().length) {
            if (allAnchorsFilled(anchored, anchors)) {
                start(level, data, player, portalY, anchors);
            } else {
                player.sendSystemMessage(message("message.sighmonk_end.crystal_wrong_place"));
            }
            return;
        }

        Set<DragonCrystalColor> missing = EnumSet.allOf(DragonCrystalColor.class);
        missing.removeAll(anchored.values());
        int anchoredColors = new HashSet<>(anchored.values()).size();
        player.sendSystemMessage(Component.translatable("message.sighmonk_end.crystal_progress",
                anchoredColors, colorList(missing)));
    }

    private static void start(ServerLevel level, DragonRitualData data, ServerPlayer player, int portalY,
            List<BlockPos> anchors) {
        if (RebornBossBridge.findAlive(level) != null) {
            player.sendSystemMessage(message("message.sighmonk_end.boss_alive"));
            return;
        }

        if (level.getDragonFight() == null || !level.getDragonFight().hasPreviouslyKilledDragon()) {
            player.sendSystemMessage(message("message.sighmonk_end.dragon_not_defeated"));
            return;
        }

        List<BlockPos> portalBlocks = RitualAnchors.portalBlocks(level, portalY);
        if (portalBlocks.isEmpty()) {
            LOGGER.warn("Refusing to start the dragon ritual: no end portal blocks found at y={}", portalY);
            return;
        }

        for (BlockPos pos : portalBlocks) {
            level.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
        }
        data.beginRitual(portalY, data.getTier(), portalBlocks, anchors);
        spawnBeamCrystals(level, anchors, new BlockPos(0, portalY, 0));
        broadcast(level, "message.sighmonk_end.ritual_started");
        LOGGER.info("Started the dragon ritual at y={} with tier {}", portalY, data.getTier());
    }

    public static void tick(ServerLevel level, DragonRitualData data) {
        for (BlockPos pos : data.getCrystalBlocks()) {
            if (!(level.getBlockState(pos).getBlock() instanceof DragonCrystalBlock)) {
                abort(level, data, "message.sighmonk_end.crystal_broken");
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
            abort(level, data, "message.sighmonk_end.ritual_failed");
            return;
        }

        grantRespawnAdvancement(level, spawn);
        removeCustomCrystals(level, data);
        removeTaggedCrystals(level, BEAM_TAG);
        data.clearRitual();
        broadcast(level, "message.sighmonk_end.ritual_complete");
        LOGGER.info("The Ender Dragon Reborn answered the ritual at {}", spawn);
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
            LOGGER.warn("The ritual failed to spawn {} at {}", RebornBossBridge.BOSS_ID, spawn);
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
        broadcast(level, messageKey);
        LOGGER.info("Aborted the dragon ritual: {}", messageKey);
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
        LOGGER.info("The Ender Dragon Reborn died; the next ritual will use tier {}", data.getTier());
    }

    public static void onLevelLoaded(ServerLevel level) {
        DragonRitualData data = DragonRitualData.get(level);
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

        LOGGER.info("A ritual portal was left closed without a reborn boss; reopening it");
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

    private static Set<DragonCrystalColor> placedColors(ServerLevel level, int portalY) {
        Set<DragonCrystalColor> colors = EnumSet.noneOf(DragonCrystalColor.class);
        for (BlockPos pos : BlockPos.betweenClosed(
                -RitualAnchors.PORTAL_SCAN_RADIUS, portalY - RitualAnchors.PORTAL_SCAN_BELOW,
                -RitualAnchors.PORTAL_SCAN_RADIUS,
                RitualAnchors.PORTAL_SCAN_RADIUS, portalY + RitualAnchors.PORTAL_SCAN_ABOVE,
                RitualAnchors.PORTAL_SCAN_RADIUS)) {
            if (level.getBlockState(pos).getBlock() instanceof DragonCrystalBlock crystal) {
                colors.add(crystal.color());
            }
        }
        return colors;
    }

    private static Map<BlockPos, DragonCrystalColor> anchorColors(ServerLevel level, List<BlockPos> anchors) {
        Map<BlockPos, DragonCrystalColor> colors = new HashMap<>();
        for (BlockPos anchor : anchors) {
            if (level.getBlockState(anchor).getBlock() instanceof DragonCrystalBlock crystal) {
                colors.put(anchor, crystal.color());
            }
        }
        return colors;
    }

    private static boolean allAnchorsFilled(Map<BlockPos, DragonCrystalColor> anchored, List<BlockPos> anchors) {
        return anchored.size() == anchors.size() && new HashSet<>(anchored.values()).size() == anchors.size();
    }

    private static Component colorList(Set<DragonCrystalColor> colors) {
        MutableComponent result = Component.empty();
        boolean first = true;
        for (DragonCrystalColor color : colors) {
            if (!first) {
                result.append(Component.literal(", "));
            }
            result.append(Component.translatable("message.sighmonk_end.color." + color.id()));
            first = false;
        }
        return result;
    }

    private static Component message(String key) {
        return Component.translatable(key).withStyle(ChatFormatting.GRAY);
    }

    private static void broadcast(ServerLevel level, String key) {
        Component message = message(key);
        for (ServerPlayer player : level.players()) {
            player.sendSystemMessage(message);
        }
    }

    private DragonRitual() {
    }
}
