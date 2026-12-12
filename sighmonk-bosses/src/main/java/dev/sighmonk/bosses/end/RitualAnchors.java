package dev.sighmonk.bosses.end;

import dev.sighmonk.bosses.SighmonkBosses;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.SpikeFeature;
import org.jetbrains.annotations.Nullable;

public final class RitualAnchors {
    /**
     * Horizontal radius around the exit portal that counts as the ritual arena. The Better End
     * Island pedestals sit at radius 8 and the tower walls at radius 14, so 12 keeps wall tops out.
     */
    public static final int RADIUS = 12;
    public static final int BELOW = 4;
    /** The pedestal surface is 12 blocks above the portal and its crystal slot one above that. */
    public static final int ABOVE = 14;
    public static final int PORTAL_SCAN_MIN_Y = 40;
    public static final int PORTAL_SCAN_MAX_Y = 100;
    public static final int PORTAL_SCAN_FALLBACK_MIN_Y = 20;
    public static final int PORTAL_SCAN_FALLBACK_MAX_Y = 160;
    public static final int PORTAL_SCAN_RADIUS = 2;
    /**
     * Horizontal offsets from the exit portal of the four pedestals on the Better End Island
     * central tower, in the order north (-z), east (+x), south (+z), west (-x).
     */
    private static final int[][] PEDESTAL_OFFSETS = {{0, -8}, {8, 0}, {0, 8}, {-8, 0}};
    public static final int PEDESTAL_SEARCH_ABOVE = 16;
    public static final int PEDESTAL_SEARCH_BELOW = 4;
    /** The bedrock pedestal surface sits this far above the portal block. */
    public static final int PEDESTAL_TOP_ABOVE = 3;
    /** A crystal this close to a slot still counts, so aiming at the pedestal is enough. */
    public static final int PEDESTAL_TOLERANCE = 1;

    public static int findPortalY(ServerLevel level) {
        int y = scanForPortal(level, PORTAL_SCAN_MIN_Y, PORTAL_SCAN_MAX_Y, 0);
        if (y != Integer.MIN_VALUE) {
            return y;
        }
        y = scanForPortal(level, PORTAL_SCAN_FALLBACK_MIN_Y, PORTAL_SCAN_FALLBACK_MAX_Y, PORTAL_SCAN_RADIUS);
        if (y != Integer.MIN_VALUE) {
            SighmonkBosses.LOGGER.info("Found the exit portal off centre at y={}", y);
        }
        return y;
    }

    private static int scanForPortal(ServerLevel level, int minY, int maxY, int radius) {
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int y = minY; y <= maxY; y++) {
            for (int x = -radius; x <= radius; x++) {
                for (int z = -radius; z <= radius; z++) {
                    if (level.getBlockState(pos.set(x, y, z)).is(Blocks.END_PORTAL)) {
                        return y;
                    }
                }
            }
        }
        return Integer.MIN_VALUE;
    }

    /** Every position inside the ritual arena around the portal, as reusable mutable positions. */
    public static Iterable<BlockPos> ritualBox(int portalY) {
        return BlockPos.betweenClosed(
                -RADIUS, portalY - BELOW, -RADIUS,
                RADIUS, portalY + ABOVE, RADIUS);
    }

    public static boolean inRange(BlockPos pos, int portalY) {
        int dx = pos.getX();
        int dz = pos.getZ();
        int dy = pos.getY() - portalY;
        return dx * dx + dz * dz <= RADIUS * RADIUS && dy >= -BELOW && dy <= ABOVE;
    }

    public static List<BlockPos> portalBlocks(ServerLevel level, int portalY) {
        List<BlockPos> blocks = new ArrayList<>();
        for (int x = -2; x <= 2; x++) {
            for (int z = -2; z <= 2; z++) {
                BlockPos pos = new BlockPos(x, portalY, z);
                if (level.getBlockState(pos).is(Blocks.END_PORTAL)) {
                    blocks.add(pos);
                }
            }
        }
        return blocks;
    }

    /**
     * The four pedestal slots around the exit portal, in north/east/south/west order. A slot is the
     * air block a crystal has to occupy: one above the top of the pedestal column at radius 8.
     *
     * <p>The Better End Island tower builds each pedestal as a six-block bedrock column whose surface
     * sits three blocks above the portal block, with the crystal slot one above that. The same columns
     * also carry a single obsidian block twelve blocks above the portal - that is the decorative arch,
     * not the pedestal - so a scan that accepts the first bedrock <em>or</em> obsidian it meets finds
     * the arch and reports a slot nine blocks above the real one. Bedrock has to win.
     */
    public static List<BlockPos> pedestalSlots(ServerLevel level, int portalY) {
        List<BlockPos> slots = new ArrayList<>(PEDESTAL_OFFSETS.length);
        for (int[] offset : PEDESTAL_OFFSETS) {
            BlockPos slot = pedestalSlot(level, offset[0], offset[1], portalY, false);
            if (slot == null) {
                slot = pedestalSlot(level, offset[0], offset[1], portalY, true);
            }
            if (slot == null) {
                SighmonkBosses.LOGGER.warn(
                        "Dragon ritual: no pedestal at x={} z={} within {} blocks of portal y={}; expected a bedrock"
                                + " top at y={} (the shape Better End Island builds)",
                        offset[0], offset[1], PEDESTAL_SEARCH_ABOVE, portalY, portalY + PEDESTAL_TOP_ABOVE);
                continue;
            }
            slots.add(slot);
        }
        if (slots.size() < PEDESTAL_OFFSETS.length) {
            SighmonkBosses.LOGGER.warn(
                    "Dragon ritual: only {} of {} pedestals found; expected slots at portal y={} +{} at the"
                            + " cardinal offsets (0,-8) (8,0) (0,8) (-8,0)",
                    slots.size(), PEDESTAL_OFFSETS.length, portalY, PEDESTAL_TOP_ABOVE + 1);
        }
        return slots;
    }

    /**
     * @param allowObsidian when {@code true} the scan also accepts obsidian, which is the fallback for
     *                      layouts that are not the Better End Island tower
     */
    @Nullable
    private static BlockPos pedestalSlot(ServerLevel level, int x, int z, int portalY, boolean allowObsidian) {
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int y = portalY + PEDESTAL_SEARCH_ABOVE; y >= portalY - PEDESTAL_SEARCH_BELOW; y--) {
            BlockState state = level.getBlockState(pos.set(x, y, z));
            boolean support = state.is(Blocks.BEDROCK) || (allowObsidian && state.is(Blocks.OBSIDIAN));
            if (!support) {
                continue;
            }
            BlockPos slot = new BlockPos(x, y + 1, z);
            if (!level.getBlockState(slot).isAir()) {
                continue;
            }
            SighmonkBosses.LOGGER.info("Dragon ritual: anchor offset ({},{}) found {} at y={} (portal{})",
                    x, z, state.getBlock().getName().getString(), y, y - portalY);
            return slot;
        }
        return null;
    }

    /** The pedestal slot a crystal belongs to, or {@code null} when it is not on a pedestal. */
    @Nullable
    public static BlockPos slotFor(List<BlockPos> slots, BlockPos pos) {
        for (BlockPos slot : slots) {
            if (Math.abs(pos.getX() - slot.getX()) <= PEDESTAL_TOLERANCE
                    && Math.abs(pos.getY() - slot.getY()) <= PEDESTAL_TOLERANCE
                    && Math.abs(pos.getZ() - slot.getZ()) <= PEDESTAL_TOLERANCE) {
                return slot;
            }
        }
        return null;
    }

    public static BlockPos towerTop(SpikeFeature.EndSpike spike) {
        return new BlockPos(spike.getCenterX(), spike.getHeight() + 1, spike.getCenterZ());
    }

    private RitualAnchors() {
    }
}
