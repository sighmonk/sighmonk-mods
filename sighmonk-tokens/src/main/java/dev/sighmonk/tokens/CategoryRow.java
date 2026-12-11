package dev.sighmonk.tokens;

import net.minecraft.resources.ResourceLocation;

/**
 * One row of the token menu: a category the player may spend into, the points it can still
 * spend, and the room it has left under its {@code spent_points_limit}.
 */
public record CategoryRow(ResourceLocation id, int pointsLeft, int room) {
}
