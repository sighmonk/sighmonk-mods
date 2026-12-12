package dev.sighmonk.end;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.feature.SpikeFeature;

public final class RitualAnchors {
    public static final int RADIUS = 7;
    public static final int PORTAL_SCAN_MIN_Y = 40;
    public static final int PORTAL_SCAN_MAX_Y = 100;
    public static final int PORTAL_SCAN_RADIUS = 16;
    public static final int PORTAL_SCAN_BELOW = 4;
    public static final int PORTAL_SCAN_ABOVE = 20;

    public static int findPortalY(ServerLevel level) {
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int y = PORTAL_SCAN_MIN_Y; y <= PORTAL_SCAN_MAX_Y; y++) {
            if (level.getBlockState(pos.set(0, y, 0)).is(Blocks.END_PORTAL)) {
                return y;
            }
        }
        return Integer.MIN_VALUE;
    }

    public static List<BlockPos> anchors(int portalY) {
        BlockPos center = new BlockPos(0, portalY + 1, 0);
        List<BlockPos> anchors = new ArrayList<>(4);
        for (Direction direction : Direction.Plane.HORIZONTAL) {
            anchors.add(center.relative(direction, RADIUS));
        }
        return anchors;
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
