package dev.sighmonk.spellsgear;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;

/** One transient attribute modifier applied by a ranged buff spell. */
public record RangedBuff(ResourceLocation attribute, ResourceLocation modifier, double amount,
                         AttributeModifier.Operation operation) {

    public static RangedBuff flat(ResourceLocation attribute, ResourceLocation modifier, double amount) {
        return new RangedBuff(attribute, modifier, amount, AttributeModifier.Operation.ADD_VALUE);
    }

    public static RangedBuff multiplied(ResourceLocation attribute, ResourceLocation modifier, double amount) {
        return new RangedBuff(attribute, modifier, amount,
                AttributeModifier.Operation.ADD_MULTIPLIED_BASE);
    }

    public RangedBuff withAmount(double newAmount) {
        return new RangedBuff(attribute, modifier, newAmount, operation);
    }
}
