package dev.sighmonk.summons;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.entity.Entity;
import org.jetbrains.annotations.Nullable;

public record SummonOrderData(
        SummonOrder order,
        @Nullable BlockPos anchor,
        double radius) {

    public static final String KEY = "sighmonk_summons";
    private static final String ORDER = "order";
    private static final String ANCHOR = "anchor";
    private static final String RADIUS = "radius";

    public static SummonOrderData follow() {
        return new SummonOrderData(SummonOrder.FOLLOW, null, 0.0D);
    }

    public static SummonOrderData order(SummonOrder order, @Nullable BlockPos anchor, double radius) {
        return new SummonOrderData(order, anchor, radius);
    }

    /** Builds the stored data for a mode picked outside the commands, e.g. from the roster. */
    public static SummonOrderData forOrder(SummonOrder order, Entity entity) {
        BlockPos anchor = order == SummonOrder.STAY ? entity.blockPosition() : null;
        double radius = order == SummonOrder.GUARD ? SummonConfig.GUARD_RADIUS.get() : 0.0D;
        return new SummonOrderData(order, anchor, radius);
    }

    public boolean hasOrder() {
        return order != SummonOrder.FOLLOW;
    }

    public boolean hasStoredData() {
        return hasOrder();
    }

    public static boolean hasStoredOrder(Entity entity) {
        return entity.getPersistentData().contains(KEY, Tag.TAG_COMPOUND);
    }

    public static SummonOrderData read(Entity entity) {
        CompoundTag root = entity.getPersistentData();
        if (!root.contains(KEY, Tag.TAG_COMPOUND)) {
            return follow();
        }
        CompoundTag tag = root.getCompound(KEY);
        SummonOrder order = SummonOrder.byStoredId(tag.getString(ORDER));
        BlockPos anchor = tag.contains(ANCHOR, Tag.TAG_LONG) ? BlockPos.of(tag.getLong(ANCHOR)) : null;
        double radius = tag.getDouble(RADIUS);
        if (order != SummonOrder.STAY) {
            anchor = null;
        }
        if (order != SummonOrder.GUARD) {
            radius = 0.0D;
        }
        return new SummonOrderData(order, anchor, radius);
    }

    public void write(Entity entity) {
        CompoundTag root = entity.getPersistentData();
        if (!hasStoredData()) {
            root.remove(KEY);
            return;
        }
        CompoundTag tag = new CompoundTag();
        if (order != SummonOrder.FOLLOW) {
            tag.putString(ORDER, order.id());
        }
        if (anchor != null) {
            tag.putLong(ANCHOR, anchor.asLong());
        }
        if (radius > 0.0D) {
            tag.putDouble(RADIUS, radius);
        }
        root.put(KEY, tag);
    }

    public static void clear(Entity entity) {
        entity.getPersistentData().remove(KEY);
    }
}
