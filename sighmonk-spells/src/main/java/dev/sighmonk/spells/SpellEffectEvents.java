package dev.sighmonk.spells;

import dev.sighmonk.spells.spell.AllForOneSpell;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.MobEffectEvent;
import org.jetbrains.annotations.Nullable;

/** Removes the All for One modifiers when its marker effect expires or is removed. */
@EventBusSubscriber(modid = SighmonkSpells.MOD_ID)
public final class SpellEffectEvents {
    @SubscribeEvent
    public static void onExpired(MobEffectEvent.Expired event) {
        clear(event.getEntity(), event.getEffectInstance());
    }

    @SubscribeEvent
    public static void onRemoved(MobEffectEvent.Remove event) {
        clear(event.getEntity(), event.getEffectInstance());
    }

    private static void clear(LivingEntity entity, @Nullable MobEffectInstance instance) {
        if (instance == null || instance.getEffect().value() != SighmonkSpells.ALL_FOR_ONE_EFFECT.get()) {
            return;
        }
        remove(entity, Attributes.MAX_HEALTH, AllForOneSpell.HEALTH_MODIFIER);
        remove(entity, Attributes.ATTACK_DAMAGE, AllForOneSpell.DAMAGE_MODIFIER);
        remove(entity, Attributes.SCALE, AllForOneSpell.SCALE_MODIFIER);
        entity.refreshDimensions();
        entity.setHealth(Math.min(entity.getHealth(), entity.getMaxHealth()));
    }

    private static void remove(LivingEntity entity, net.minecraft.core.Holder<net.minecraft.world.entity.ai.attributes.Attribute> attribute,
            net.minecraft.resources.ResourceLocation id) {
        AttributeInstance instance = entity.getAttribute(attribute);
        if (instance != null) {
            instance.removeModifier(id);
        }
    }

    private SpellEffectEvents() {
    }
}
