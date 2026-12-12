package dev.sighmonk.spellsgear.gear.unlock;

import net.minecraft.resources.ResourceLocation;

/**
 * One skill reward that handed an item to a player.
 *
 * @param item   id of the granted item
 * @param source stable id of the skill reward that owns this grant, so a respec removes only the
 *               items whose nodes were lost
 */
public record ItemGrant(ResourceLocation item, String source) {
}
