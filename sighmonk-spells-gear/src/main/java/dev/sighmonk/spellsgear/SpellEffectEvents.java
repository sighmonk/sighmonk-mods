package dev.sighmonk.spellsgear;

import dev.sighmonk.spellsgear.spell.AllForOneSpell;
import dev.sighmonk.spellsgear.spell.MarksmansFocusSpell;
import dev.sighmonk.spellsgear.spell.PiercingVolleySpell;
import dev.sighmonk.spellsgear.spell.SteadyAimSpell;
import dev.sighmonk.spellsgear.spell.TauntSpell;
import dev.sighmonk.spellsgear.spell.TauntTracker;
import dev.sighmonk.spellsgear.spell.TrueShotSpell;
import dev.sighmonk.spellsgear.spell.UnendingPowderSpell;
import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.living.MobEffectEvent;
import org.jetbrains.annotations.Nullable;

/** Removes the temporary attribute modifiers when their marker effect expires or is removed. */
@EventBusSubscriber(modid = SighmonkSpellsGear.MOD_ID)
public final class SpellEffectEvents {
    @SubscribeEvent
    public static void onExpired(MobEffectEvent.Expired event) {
        clear(event.getEntity(), event.getEffectInstance());
    }

    @SubscribeEvent
    public static void onRemoved(MobEffectEvent.Remove event) {
        clear(event.getEntity(), event.getEffectInstance());
    }

    /** Taunt doubles as thorns: attackers take half of the damage back while it lasts. */
    @SubscribeEvent
    public static void onIncomingDamage(LivingIncomingDamageEvent event) {
        if (!(event.getEntity() instanceof Mob summon)
                || !summon.hasEffect(SighmonkSpellsGear.TAUNT_EFFECT)) {
            return;
        }
        Entity direct = event.getSource().getDirectEntity();
        if (!(direct instanceof LivingEntity attacker) || attacker == summon
                || attacker.hasEffect(SighmonkSpellsGear.TAUNT_EFFECT)
                || SpellSummons.isFriendly(attacker)) {
            return;
        }
        attacker.hurt(summon.damageSources().thorns(summon), Math.max(1.0F, event.getAmount() * 0.5F));
    }

    private static void clear(LivingEntity entity, @Nullable MobEffectInstance instance) {
        if (instance == null) {
            return;
        }
        MobEffect effect = instance.getEffect().value();
        if (effect == SighmonkSpellsGear.ALL_FOR_ONE_EFFECT.get()) {
            remove(entity, Attributes.MAX_HEALTH, AllForOneSpell.HEALTH_MODIFIER);
            remove(entity, Attributes.ATTACK_DAMAGE, AllForOneSpell.DAMAGE_MODIFIER);
            remove(entity, Attributes.SCALE, AllForOneSpell.SCALE_MODIFIER);
        } else if (effect == SighmonkSpellsGear.TAUNT_EFFECT.get()) {
            TauntSpell.removeBonus(entity);
            if (entity instanceof Mob mob) {
                TauntTracker.remove(mob);
            }
        } else if (effect == SighmonkSpellsGear.MARKSMANS_FOCUS_EFFECT.get()) {
            MarksmansFocusSpell.clear(entity);
        } else if (effect == SighmonkSpellsGear.STEADY_AIM_EFFECT.get()) {
            SteadyAimSpell.clear(entity);
        } else if (effect == SighmonkSpellsGear.PIERCING_VOLLEY_EFFECT.get()) {
            PiercingVolleySpell.clear(entity);
        } else if (effect == SighmonkSpellsGear.UNENDING_POWDER_EFFECT.get()) {
            UnendingPowderSpell.clear(entity);
        } else if (effect == SighmonkSpellsGear.TRUE_SHOT_EFFECT.get()) {
            TrueShotSpell.clear(entity);
        } else {
            return;
        }
        entity.refreshDimensions();
        entity.setHealth(Math.min(entity.getHealth(), entity.getMaxHealth()));
    }

    private static void remove(LivingEntity entity, Holder<Attribute> attribute, ResourceLocation id) {
        AttributeInstance instance = entity.getAttribute(attribute);
        if (instance != null) {
            instance.removeModifier(id);
        }
    }

    private SpellEffectEvents() {
    }
}
