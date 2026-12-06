package dev.sighmonk.summons;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.entity.Entity;
import org.jetbrains.annotations.Nullable;

public record SummonOrderData(
        SummonOrder order,
        @Nullable BlockPos anchor,
        double radius,
        SummonRole role) {

    public static final String KEY = "sighmonk_summons";
    private static final String ORDER = "order";
    private static final String ANCHOR = "anchor";
    private static final String RADIUS = "radius";
    private static final String ROLE = "role";

    public static SummonOrderData follow() {
        return new SummonOrderData(SummonOrder.FOLLOW, null, 0.0D, SummonRole.DEFEND);
    }

    public static SummonOrderData order(SummonOrder order, @Nullable BlockPos anchor, double radius) {
        return new SummonOrderData(order, anchor, radius, SummonRole.DEFEND);
    }

    public SummonOrderData withRole(SummonRole role) {
        return new SummonOrderData(order, anchor, radius, role);
    }

    public boolean hasOrder() {
        return order != SummonOrder.FOLLOW;
    }

    public boolean hasStoredData() {
        return hasOrder() || role != SummonRole.DEFEND;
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
        SummonRole role = SummonRole.byId(tag.getString(ROLE)).orElse(SummonRole.DEFEND);
        if (order != SummonOrder.STAY) {
            anchor = null;
        }
        if (order != SummonOrder.GUARD) {
            radius = 0.0D;
        }
        return new SummonOrderData(order, anchor, radius, role);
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
        if (role != SummonRole.DEFEND) {
            tag.putString(ROLE, role.id());
        }
        root.put(KEY, tag);
    }

    public static void clear(Entity entity) {
        entity.getPersistentData().remove(KEY);
    }
}
