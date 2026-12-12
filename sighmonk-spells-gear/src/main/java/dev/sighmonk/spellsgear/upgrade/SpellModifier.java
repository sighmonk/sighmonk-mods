package dev.sighmonk.spellsgear.upgrade;

import net.minecraft.resources.ResourceLocation;

/**
 * One already-stacked modifier: {@code value} is the configured value multiplied by the reward
 * count, so a two-rank node only needs a single entry.
 *
 * @param source stable id of the skill reward that owns this modifier, used to remove exactly that
 *               reward when the node is locked or the tree is respecced
 */
public record SpellModifier(ResourceLocation spell, SpellStat stat, String source,
        SpellModifierOperation operation, double value) {
}
