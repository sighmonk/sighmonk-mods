package dev.sighmonk.tokens;

import net.minecraft.resources.ResourceLocation;

/** One row of the token menu: a category the player may spend into and its points left. */
public record CategoryRow(ResourceLocation id, int pointsLeft) {
}
