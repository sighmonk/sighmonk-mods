package dev.sighmonk.spellsgear.unlock;

import net.minecraft.resources.ResourceLocation;

/**
 * One skill reward that granted a spell to a player.
 *
 * @param spell  id of the gated spell
 * @param source stable id of the skill reward that owns this grant, so a respec removes only the
 *               spells whose nodes were lost
 */
public record SpellGrant(ResourceLocation spell, String source) {
}
