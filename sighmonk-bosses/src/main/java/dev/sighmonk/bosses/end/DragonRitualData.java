package dev.sighmonk.bosses.end;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.datafix.DataFixTypes;
import net.minecraft.world.level.saveddata.SavedData;

public final class DragonRitualData extends SavedData {
    public static final int STAGE_NONE = 0;
    /** Stages 1 to 3 mirror vanilla {@code DragonRespawnAnimation}: preparing, pillars, summoning. */
    public static final int STAGE_PREPARE = 1;
    public static final int STAGE_PILLARS = 2;
    public static final int STAGE_SUMMON = 3;
    public static final int FIRST_TIER = 1;
    public static final int MAX_TIER = 12;

    private static final String FILE_NAME = "sighmonk_end_ritual";

    private boolean active;
    private int stage = STAGE_NONE;
    private int ticks;
    private int towersSpawned;
    private int portalX;
    private int portalY = Integer.MIN_VALUE;
    private int portalZ;
    private int tier = FIRST_TIER;
    private int activeTier = FIRST_TIER;
    private final List<BlockPos> portalBlocks = new ArrayList<>();
    private final List<BlockPos> crystalBlocks = new ArrayList<>();

    public static DragonRitualData get(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(
                new SavedData.Factory<>(DragonRitualData::new, DragonRitualData::load, DataFixTypes.LEVEL),
                FILE_NAME);
    }

    private static DragonRitualData load(CompoundTag tag, HolderLookup.Provider registries) {
        DragonRitualData data = new DragonRitualData();
        data.active = tag.getBoolean("active");
        data.stage = tag.getInt("stage");
        data.ticks = tag.getInt("ticks");
        data.towersSpawned = tag.getInt("towers");
        data.portalX = tag.getInt("portal_x");
        data.portalY = tag.contains("portal_y") ? tag.getInt("portal_y") : Integer.MIN_VALUE;
        data.portalZ = tag.getInt("portal_z");
        data.tier = clampTier(tag.getInt("tier"));
        data.activeTier = clampTier(tag.getInt("active_tier"));
        readPositions(tag.getLongArray("portal"), data.portalBlocks);
        readPositions(tag.getLongArray("crystals"), data.crystalBlocks);
        return data;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        tag.putBoolean("active", active);
        tag.putInt("stage", stage);
        tag.putInt("ticks", ticks);
        tag.putInt("towers", towersSpawned);
        tag.putInt("portal_x", portalX);
        if (portalY != Integer.MIN_VALUE) {
            tag.putInt("portal_y", portalY);
        }
        tag.putInt("portal_z", portalZ);
        tag.putInt("tier", tier);
        tag.putInt("active_tier", activeTier);
        tag.putLongArray("portal", encodePositions(portalBlocks));
        tag.putLongArray("crystals", encodePositions(crystalBlocks));
        return tag;
    }

    public void beginRitual(int portalX, int portalY, int portalZ, int tier, List<BlockPos> crystals) {
        this.active = true;
        this.stage = STAGE_PREPARE;
        this.ticks = 0;
        this.towersSpawned = 0;
        this.portalX = portalX;
        this.portalY = portalY;
        this.portalZ = portalZ;
        this.activeTier = clampTier(tier);
        this.portalBlocks.clear();
        this.crystalBlocks.clear();
        this.crystalBlocks.addAll(crystals);
        setDirty();
    }

    public void clearRitual() {
        active = false;
        stage = STAGE_NONE;
        ticks = 0;
        towersSpawned = 0;
        crystalBlocks.clear();
        setDirty();
    }

    public void setPortalBlocks(List<BlockPos> blocks) {
        portalBlocks.clear();
        portalBlocks.addAll(blocks);
        setDirty();
    }

    public void clearPortal() {
        portalBlocks.clear();
        portalX = 0;
        portalY = Integer.MIN_VALUE;
        portalZ = 0;
        setDirty();
    }

    public boolean isActive() {
        return active;
    }

    public int getStage() {
        return stage;
    }

    public void setStage(int stage) {
        this.stage = stage;
        setDirty();
    }

    public int getTicks() {
        return ticks;
    }

    public void setTicks(int ticks) {
        this.ticks = ticks;
        setDirty();
    }

    public int getTowersSpawned() {
        return towersSpawned;
    }

    public void setTowersSpawned(int towersSpawned) {
        this.towersSpawned = towersSpawned;
        setDirty();
    }

    public int getPortalX() {
        return portalX;
    }

    public int getPortalY() {
        return portalY;
    }

    public int getPortalZ() {
        return portalZ;
    }

    public int getTier() {
        return tier;
    }

    public void setTier(int tier) {
        this.tier = clampTier(tier);
        setDirty();
    }

    public int getActiveTier() {
        return activeTier;
    }

    public boolean hasClosedPortal() {
        return !portalBlocks.isEmpty();
    }

    public List<BlockPos> getPortalBlocks() {
        return List.copyOf(portalBlocks);
    }

    public List<BlockPos> getCrystalBlocks() {
        return List.copyOf(crystalBlocks);
    }

    private static int clampTier(int value) {
        return Math.max(FIRST_TIER, Math.min(value, MAX_TIER));
    }

    private static void readPositions(long[] encoded, List<BlockPos> target) {
        target.clear();
        for (long value : encoded) {
            target.add(BlockPos.of(value));
        }
    }

    private static long[] encodePositions(List<BlockPos> positions) {
        return positions.stream().mapToLong(BlockPos::asLong).toArray();
    }
}
