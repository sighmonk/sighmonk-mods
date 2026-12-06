package dev.sighmonk.summons.client;

import dev.sighmonk.summons.SummonOrder;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

public enum WheelAction {
    FOLLOW("follow", Items.LEAD, SummonOrder.FOLLOW.color(), "summons follow"),
    STAY("stay", Items.OAK_FENCE, SummonOrder.STAY.color(), "summons stay"),
    GUARD("guard", Items.SHIELD, SummonOrder.GUARD.color(), "summons guard"),
    AGGRESSIVE("aggressive", Items.IRON_SWORD, SummonOrder.AGGRESSIVE.color(), "summons aggressive"),
    SMART("smart", Items.COMPARATOR, 0xFF4DE0E0, "summons smart"),
    RECALL("recall", Items.ENDER_PEARL, 0xFFB36BFF, "summons recall"),
    ROSTER("roster", Items.WRITABLE_BOOK, 0xFFDDDDDD, null);

    private final String id;
    private final Item icon;
    private final int color;
    private final String command;

    WheelAction(String id, Item icon, int color, String command) {
        this.id = id;
        this.icon = icon;
        this.color = color;
        this.command = command;
    }

    public String id() {
        return id;
    }

    public Item icon() {
        return icon;
    }

    public int color() {
        return color;
    }

    public String command() {
        return command;
    }

    public Component label() {
        return Component.translatable("screen.sighmonk_summons." + id);
    }

    public Component description() {
        return Component.translatable("screen.sighmonk_summons." + id + ".desc");
    }

    public boolean isRecall() {
        return this == RECALL;
    }

    public boolean isRoster() {
        return this == ROSTER;
    }

    public boolean isCoolingDown() {
        return isRecall() && SummonClientState.recallReadyTicks() > 0;
    }

    public boolean isLocked() {
        return SummonClientState.lockedOrders().contains(id);
    }

    public static WheelAction byId(String id) {
        for (WheelAction action : values()) {
            if (action.id.equals(id)) {
                return action;
            }
        }
        return FOLLOW;
    }
}
