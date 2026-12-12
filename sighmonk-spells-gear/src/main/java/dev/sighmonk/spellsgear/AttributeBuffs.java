package dev.sighmonk.spellsgear;

import java.util.List;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;

/** Applies and clears attribute modifiers whose attributes may belong to optional mods. */
public final class AttributeBuffs {

    public static ResourceLocation attribute(String namespace, String path) {
        return ResourceLocation.fromNamespaceAndPath(namespace, path);
    }

    public static ResourceLocation modifier(String path) {
        return ResourceLocation.fromNamespaceAndPath(SighmonkSpellsGear.MOD_ID, path);
    }

    public static void apply(LivingEntity entity, List<RangedBuff> buffs) {
        for (RangedBuff buff : buffs) {
            AttributeInstance instance = instance(entity, buff.attribute());
            if (instance == null) {
                continue;
            }
            instance.removeModifier(buff.modifier());
            instance.addTransientModifier(new AttributeModifier(buff.modifier(), buff.amount(),
                    buff.operation()));
        }
    }

    public static void clear(LivingEntity entity, List<RangedBuff> buffs) {
        for (RangedBuff buff : buffs) {
            AttributeInstance instance = instance(entity, buff.attribute());
            if (instance != null) {
                instance.removeModifier(buff.modifier());
            }
        }
    }

    private static AttributeInstance instance(LivingEntity entity, ResourceLocation attributeId) {
        Holder<Attribute> holder = BuiltInRegistries.ATTRIBUTE.getHolder(attributeId).orElse(null);
        return holder == null ? null : entity.getAttribute(holder);
    }

    private AttributeBuffs() {
    }
}
