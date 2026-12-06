package dev.sighmonk.summons;

import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.entity.Entity;
import org.jetbrains.annotations.Nullable;

public record SummonOrderData(
        SummonOrder order,
        @Nullable BlockPos anchor,
        @Nullable UUID target,
        double radius,
        @Nullable SummonOrder previousOrder,
        @Nullable BlockPos previousAnchor) {

    public static final String KEY = "sighmonk_summons";
    private static final String ORDER = "order";
    private static final String ANCHOR = "anchor";
    private static final String TARGET = "target";
    private static final String RADIUS = "radius";
    private static final String PREVIOUS_ORDER = "previous_order";
    private static final String PREVIOUS_ANCHOR = "previous_anchor";

    public static SummonOrderData follow() {
        return new SummonOrderData(SummonOrder.FOLLOW, null, null, 0.0D, null, null);
    }

    public static SummonOrderData order(SummonOrder order, @Nullable BlockPos anchor, double radius) {
        return new SummonOrderData(order, anchor, null, radius, null, null);
    }

    public SummonOrderData asAttack(UUID target) {
        SummonOrder previous = order == SummonOrder.ATTACK && previousOrder != null ? previousOrder : order;
        BlockPos previousAnchor = order == SummonOrder.ATTACK ? this.previousAnchor : anchor;
        return new SummonOrderData(SummonOrder.ATTACK, null, target, 0.0D, previous, previousAnchor);
    }

    public SummonOrderData restorePrevious() {
        if (previousOrder == null || previousOrder == SummonOrder.ATTACK) {
            return follow();
        }
        return new SummonOrderData(previousOrder, previousAnchor, null, 0.0D, null, null);
    }

    public boolean hasOrder() {
        return order != SummonOrder.FOLLOW;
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
        SummonOrder order = SummonOrder.byId(tag.getString(ORDER)).orElse(SummonOrder.FOLLOW);
        BlockPos anchor = tag.contains(ANCHOR, Tag.TAG_LONG) ? BlockPos.of(tag.getLong(ANCHOR)) : null;
        UUID target = tag.hasUUID(TARGET) ? tag.getUUID(TARGET) : null;
        double radius = tag.getDouble(RADIUS);
        SummonOrder previousOrder = SummonOrder.byId(tag.getString(PREVIOUS_ORDER)).orElse(null);
        BlockPos previousAnchor = tag.contains(PREVIOUS_ANCHOR, Tag.TAG_LONG)
                ? BlockPos.of(tag.getLong(PREVIOUS_ANCHOR))
                : null;
        return new SummonOrderData(order, anchor, target, radius, previousOrder, previousAnchor);
    }

    public void write(Entity entity) {
        CompoundTag root = entity.getPersistentData();
        if (!hasOrder()) {
            root.remove(KEY);
            return;
        }
        CompoundTag tag = new CompoundTag();
        tag.putString(ORDER, order.id());
        if (anchor != null) {
            tag.putLong(ANCHOR, anchor.asLong());
        }
        if (target != null) {
            tag.putUUID(TARGET, target);
        }
        if (radius > 0.0D) {
            tag.putDouble(RADIUS, radius);
        }
        if (previousOrder != null && previousOrder != SummonOrder.ATTACK) {
            tag.putString(PREVIOUS_ORDER, previousOrder.id());
        }
        if (previousAnchor != null) {
            tag.putLong(PREVIOUS_ANCHOR, previousAnchor.asLong());
        }
        root.put(KEY, tag);
    }

    public static void clear(Entity entity) {
        entity.getPersistentData().remove(KEY);
    }
}
