package dev.sighmonk.end;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.feature.SpikeFeature;

public final class RitualAnchors {
    /**
     * Horizontal radius around the exit portal that counts as the ritual arena. The Better End
     * Island pedestals sit at radius 8 and the tower walls at radius 14, so 12 keeps wall tops out.
     */
    public static final int RADIUS = 12;
    public static final int BELOW = 4;
    public static final int ABOVE = 10;
    public static final int PORTAL_SCAN_MIN_Y = 40;
    public static final int PORTAL_SCAN_MAX_Y = 100;
    public static final int PORTAL_SCAN_FALLBACK_MIN_Y = 20;
    public static final int PORTAL_SCAN_FALLBACK_MAX_Y = 160;
    public static final int PORTAL_SCAN_RADIUS = 2;

    public static int findPortalY(ServerLevel level) {
        int y = scanForPortal(level, PORTAL_SCAN_MIN_Y, PORTAL_SCAN_MAX_Y, 0);
        if (y != Integer.MIN_VALUE) {
            return y;
        }
        y = scanForPortal(level, PORTAL_SCAN_FALLBACK_MIN_Y, PORTAL_SCAN_FALLBACK_MAX_Y, PORTAL_SCAN_RADIUS);
        if (y != Integer.MIN_VALUE) {
            SighmonkEnd.LOGGER.info("Found the exit portal off centre at y={}", y);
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

    public static BlockPos towerTop(SpikeFeature.EndSpike spike) {
        return new BlockPos(spike.getCenterX(), spike.getHeight() + 1, spike.getCenterZ());
    }

    private RitualAnchors() {
    }
}
