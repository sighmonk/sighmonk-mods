package dev.sighmonk.spellsgear.spell;

import dev.sighmonk.spellsgear.SighmonkSpellsGear;
import dev.sighmonk.spellsgear.SpellSummons;
import io.redspace.ironsspellbooks.api.config.DefaultConfig;
import io.redspace.ironsspellbooks.api.magic.MagicData;
import io.redspace.ironsspellbooks.api.registry.SchoolRegistry;
import io.redspace.ironsspellbooks.api.spells.AbstractSpell;
import io.redspace.ironsspellbooks.api.spells.CastSource;
import io.redspace.ironsspellbooks.api.spells.CastType;
import io.redspace.ironsspellbooks.api.spells.SpellAnimations;
import io.redspace.ironsspellbooks.api.spells.SpellRarity;
import io.redspace.ironsspellbooks.api.util.AnimationHolder;
import java.util.List;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.level.Level;

/**
 * Makes the caster's summons the centre of attention: they gain 40% max health for 15 seconds and
 * nearby enemies are forced onto them for the same time.
 */
public final class TauntSpell extends AbstractSpell {
    public static final ResourceLocation HEALTH_MODIFIER =
            ResourceLocation.fromNamespaceAndPath(SighmonkSpellsGear.MOD_ID, "taunt_health");
    public static final ResourceLocation SCALE_MODIFIER =
            ResourceLocation.fromNamespaceAndPath(SighmonkSpellsGear.MOD_ID, "taunt_scale");

    private static final int DURATION_TICKS = 300;
    private static final double HEALTH_BONUS = 0.4D;
    private static final double SCALE_BONUS = 0.15D;
    private static final double TAUNT_RADIUS = 12.0D;
    private static final DefaultConfig CONFIG = new DefaultConfig()
            .setMinRarity(SpellRarity.UNCOMMON)
            .setSchoolResource(SchoolRegistry.EVOCATION_RESOURCE)
            .setMaxLevel(3)
            .setCooldownSeconds(30.0D)
            .setAllowCrafting(true)
            .build();

    public TauntSpell() {
        this.baseManaCost = 30;
        this.manaCostPerLevel = 10;
        this.baseSpellPower = 10;
        this.spellPowerPerLevel = 5;
        this.castTime = 10;
    }

    @Override
    public ResourceLocation getSpellResource() {
        return ResourceLocation.fromNamespaceAndPath(SighmonkSpellsGear.MOD_ID, "taunt");
    }

    @Override
    public DefaultConfig getDefaultConfig() {
        return CONFIG;
    }

    @Override
    public CastType getCastType() {
        return CastType.LONG;
    }

    @Override
    public AnimationHolder getCastStartAnimation() {
        return SpellAnimations.SELF_CAST_ANIMATION;
    }

    @Override
    public AnimationHolder getCastFinishAnimation() {
        return SpellAnimations.ANIMATION_LONG_CAST_FINISH;
    }

    @Override
    public boolean checkPreCastConditions(Level level, int spellLevel, LivingEntity entity,
            MagicData playerMagicData) {
        return entity instanceof ServerPlayer player && !SpellSummons.owned(player).isEmpty();
    }

    @Override
    public void onCast(Level level, int spellLevel, LivingEntity entity, CastSource castSource,
            MagicData playerMagicData) {
        if (!(level instanceof ServerLevel serverLevel) || !(entity instanceof ServerPlayer player)) {
            return;
        }
        List<Mob> summons = SpellSummons.owned(player);
        if (summons.isEmpty()) {
            return;
        }
        long expiresAt = serverLevel.getGameTime() + DURATION_TICKS;
        for (Mob summon : summons) {
            double bonus = summon.getMaxHealth() * HEALTH_BONUS;
            AttributeInstance health = summon.getAttribute(Attributes.MAX_HEALTH);
            if (health != null) {
                health.removeModifier(HEALTH_MODIFIER);
                health.addTransientModifier(new AttributeModifier(HEALTH_MODIFIER, bonus,
                        AttributeModifier.Operation.ADD_VALUE));
            }
            AttributeInstance scale = summon.getAttribute(Attributes.SCALE);
            if (scale != null) {
                scale.removeModifier(SCALE_MODIFIER);
                scale.addTransientModifier(new AttributeModifier(SCALE_MODIFIER, SCALE_BONUS,
                        AttributeModifier.Operation.ADD_VALUE));
            }
            summon.refreshDimensions();
            summon.setHealth((float) (summon.getHealth() + bonus));
            summon.addEffect(new MobEffectInstance(SighmonkSpellsGear.TAUNT_EFFECT, DURATION_TICKS, 0,
                    false, false, true));
            TauntTracker.add(summon, expiresAt);
            serverLevel.sendParticles(ParticleTypes.ANGRY_VILLAGER, summon.getX(),
                    summon.getY() + summon.getBbHeight() * 0.8D, summon.getZ(), 6, 0.4D, 0.2D, 0.4D, 0.0D);
        }

        for (Mob enemy : serverLevel.getEntitiesOfClass(Mob.class,
                player.getBoundingBox().inflate(TAUNT_RADIUS),
                mob -> mob instanceof Enemy
                        && !summons.contains(mob)
                        && !SpellSummons.isFriendly(mob))) {
            Mob nearest = nearestSummon(enemy, summons);
            if (nearest != null && enemy.canAttack(nearest)) {
                enemy.setTarget(nearest);
            }
        }

        serverLevel.sendParticles(ParticleTypes.SONIC_BOOM, player.getX(), player.getY() + 1.0D,
                player.getZ(), 1, 0.0D, 0.0D, 0.0D, 0.0D);
        serverLevel.playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.RAVAGER_ROAR, SoundSource.PLAYERS, 1.0F, 1.1F);
    }

    private static Mob nearestSummon(Mob enemy, List<Mob> summons) {
        Mob nearest = null;
        double best = Double.MAX_VALUE;
        for (Mob summon : summons) {
            double distance = enemy.distanceToSqr(summon);
            if (distance < best) {
                best = distance;
                nearest = summon;
            }
        }
        return nearest;
    }

    public static void removeBonus(LivingEntity summon) {
        AttributeInstance health = summon.getAttribute(Attributes.MAX_HEALTH);
        if (health != null) {
            health.removeModifier(HEALTH_MODIFIER);
        }
        AttributeInstance scale = summon.getAttribute(Attributes.SCALE);
        if (scale != null) {
            scale.removeModifier(SCALE_MODIFIER);
        }
    }
}
