package dev.sighmonk.tokens;

import net.minecraft.resources.ResourceLocation;

/**
 * One row of the token menu: a category the player may spend into, the points it can still
 * spend, and the room it has left under its {@code spent_points_limit}.
 */
public record CategoryRow(ResourceLocation id, int pointsLeft, int room) {
    /**
     * The points this tree can hold in total, i.e. what the player holds plus what the tree
     * can still take. {@code -1} when the limit is unknown, so the screen can fall back to
     * showing the held points alone.
     */
    public int cap() {
        return room < 0 ? -1 : pointsLeft + room;
    }

    public boolean isFull() {
        return room == 0;
    }
}
