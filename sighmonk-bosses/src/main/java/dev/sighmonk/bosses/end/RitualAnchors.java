package dev.sighmonk.bosses.end;

import dev.sighmonk.bosses.SighmonkBosses;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.feature.SpikeFeature;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public final class RitualAnchors {
    /** Horizontal radius of the ritual arena, and how close a player has to stand to start it. */
    public static final int RADIUS = 16;
    public static final int BELOW = 8;
    public static final int ABOVE = 20;
    public static final int PORTAL_SCAN_MIN_Y = 40;
    public static final int PORTAL_SCAN_MAX_Y = 100;
    public static final int PORTAL_SCAN_FALLBACK_MIN_Y = 20;
    public static final int PORTAL_SCAN_FALLBACK_MAX_Y = 160;
    public static final int PORTAL_SCAN_RADIUS = 2;
    /** The exit portal is at most five blocks wide, so a three block margin covers every layout. */
    private static final int PORTAL_SEARCH_MARGIN = 3;

    /**
     * The exit portal of the End.
     *
     * <p>The portal is not guaranteed to sit at {@code x=0, z=0}: Better End Island moves the whole
     * podium, so the ritual has to centre itself on the blocks it actually finds instead of on the
     * origin.</p>
     */
    public record Portal(int x, int y, int z) {
        public Vec3 center() {
            return new Vec3(x + 0.5D, y + 0.5D, z + 0.5D);
        }
    }

    @Nullable
    public static Portal findPortal(ServerLevel level) {
        Portal portal = scanForPortal(level, PORTAL_SCAN_MIN_Y, PORTAL_SCAN_MAX_Y, 0);
        if (portal != null) {
            return portal;
        }
        return scanForPortal(level, PORTAL_SCAN_FALLBACK_MIN_Y, PORTAL_SCAN_FALLBACK_MAX_Y,
                PORTAL_SCAN_RADIUS);
    }

    /** True when every chunk the portal and arena scans may read from is fully loaded. */
    public static boolean arenaChunksLoaded(ServerLevel level) {
        int extent = RADIUS + PORTAL_SCAN_RADIUS + PORTAL_SEARCH_MARGIN;
        int minChunk = SectionPos.blockToSectionCoord(-extent);
        int maxChunk = SectionPos.blockToSectionCoord(extent);
        for (int x = minChunk; x <= maxChunk; x++) {
            for (int z = minChunk; z <= maxChunk; z++) {
                if (!level.hasChunk(x, z)) {
                    return false;
                }
            }
        }
        return true;
    }

    /** Block state without forcing a chunk load; null when the position's chunk is not loaded. */
    @Nullable
    public static BlockState getBlockStateIfLoaded(ServerLevel level, BlockPos pos) {
        LevelChunk chunk = level.getChunkSource().getChunkNow(
                SectionPos.blockToSectionCoord(pos.getX()), SectionPos.blockToSectionCoord(pos.getZ()));
        return chunk == null ? null : chunk.getBlockState(pos);
    }

    @Nullable
    private static Portal scanForPortal(ServerLevel level, int minY, int maxY, int radius) {
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int y = minY; y <= maxY; y++) {
            for (int x = -radius; x <= radius; x++) {
                for (int z = -radius; z <= radius; z++) {
                    BlockState state = getBlockStateIfLoaded(level, pos.set(x, y, z));
                    if (state != null && state.is(Blocks.END_PORTAL)) {
                        Portal portal = centerPortal(level, x, z, y);
                        if (portal.x() != 0 || portal.z() != 0) {
                            SighmonkBosses.LOGGER.debug("Dragon ritual: exit portal centred on {} {} {}",
                                    portal.x(), portal.y(), portal.z());
                        }
                        return portal;
                    }
                }
            }
        }
        return null;
    }

    /** Averages every portal block around the one that was found so the arena is centred on the portal. */
    private static Portal centerPortal(ServerLevel level, int centerX, int centerZ, int y) {
        int minX = Integer.MAX_VALUE;
        int maxX = Integer.MIN_VALUE;
        int minZ = Integer.MAX_VALUE;
        int maxZ = Integer.MIN_VALUE;
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int x = centerX - PORTAL_SEARCH_MARGIN; x <= centerX + PORTAL_SEARCH_MARGIN; x++) {
            for (int z = centerZ - PORTAL_SEARCH_MARGIN; z <= centerZ + PORTAL_SEARCH_MARGIN; z++) {
                BlockState state = getBlockStateIfLoaded(level, pos.set(x, y, z));
                if (state == null || !state.is(Blocks.END_PORTAL)) {
                    continue;
                }
                minX = Math.min(minX, x);
                maxX = Math.max(maxX, x);
                minZ = Math.min(minZ, z);
                maxZ = Math.max(maxZ, z);
            }
        }
        if (minX == Integer.MAX_VALUE) {
            return new Portal(centerX, y, centerZ);
        }
        return new Portal((minX + maxX) / 2, y, (minZ + maxZ) / 2);
    }

    /** Every position inside the ritual arena around the portal, as reusable mutable positions. */
    public static Iterable<BlockPos> arenaBox(Portal portal) {
        return BlockPos.betweenClosed(
                portal.x() - RADIUS, portal.y() - BELOW, portal.z() - RADIUS,
                portal.x() + RADIUS, portal.y() + ABOVE, portal.z() + RADIUS);
    }

    public static boolean inArena(BlockPos pos, Portal portal) {
        int dx = pos.getX() - portal.x();
        int dz = pos.getZ() - portal.z();
        int dy = pos.getY() - portal.y();
        return dx * dx + dz * dz <= RADIUS * RADIUS && dy >= -BELOW && dy <= ABOVE;
    }

    public static List<BlockPos> portalBlocks(ServerLevel level, Portal portal) {
        List<BlockPos> blocks = new ArrayList<>();
        for (int x = portal.x() - PORTAL_SEARCH_MARGIN; x <= portal.x() + PORTAL_SEARCH_MARGIN; x++) {
            for (int z = portal.z() - PORTAL_SEARCH_MARGIN; z <= portal.z() + PORTAL_SEARCH_MARGIN; z++) {
                BlockPos pos = new BlockPos(x, portal.y(), z);
                if (level.getBlockState(pos).is(Blocks.END_PORTAL)) {
                    blocks.add(pos);
                }
            }
        }
        return blocks;
    }

    public static BlockPos towerTop(SpikeFeature.EndSpike spike) {
        return new BlockPos(spike.getCenterX(), spike.getHeight() + 1, spike.getCenterZ());
    }

    private RitualAnchors() {
    }
}
