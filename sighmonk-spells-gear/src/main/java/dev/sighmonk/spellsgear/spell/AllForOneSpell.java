package dev.sighmonk.spellsgear.spell;

import dev.sighmonk.spellsgear.SighmonkSpellsGear;
import dev.sighmonk.spellsgear.SighmonkSpellsConfig;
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
import io.redspace.ironsspellbooks.capabilities.magic.SummonManager;
import java.util.ArrayList;
import java.util.Comparator;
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
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

/**
 * Consumes every other owned summon (Iron's summons only) into one vessel: half of each absorbed
 * summon's max health and attack damage for 30 seconds, with a size increase.
 */
public final class AllForOneSpell extends AbstractSpell {
    public static final ResourceLocation HEALTH_MODIFIER =
            ResourceLocation.fromNamespaceAndPath(SighmonkSpellsGear.MOD_ID, "all_for_one_health");
    public static final ResourceLocation DAMAGE_MODIFIER =
            ResourceLocation.fromNamespaceAndPath(SighmonkSpellsGear.MOD_ID, "all_for_one_damage");
    public static final ResourceLocation SCALE_MODIFIER =
            ResourceLocation.fromNamespaceAndPath(SighmonkSpellsGear.MOD_ID, "all_for_one_scale");

    private static final double TRANSFER_RATIO = 0.5D;
    private static final int BUFF_TICKS = 600;
    private static final double SCALE_STEP = 0.1D;
    private static final DefaultConfig CONFIG = new DefaultConfig()
            .setMinRarity(SpellRarity.EPIC)
            .setSchoolResource(SchoolRegistry.NATURE_RESOURCE)
            .setMaxLevel(4)
            .setCooldownSeconds(60.0D)
            .setAllowCrafting(true)
            .build();

    public AllForOneSpell() {
        this.baseManaCost = 80;
        this.manaCostPerLevel = 20;
        this.baseSpellPower = 20;
        this.spellPowerPerLevel = 10;
        this.castTime = 10;
    }

    @Override
    public ResourceLocation getSpellResource() {
        return ResourceLocation.fromNamespaceAndPath(SighmonkSpellsGear.MOD_ID, "all_for_one");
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
        return SpellAnimations.SELF_CAST_TWO_HANDS;
    }

    @Override
    public AnimationHolder getCastFinishAnimation() {
        return SpellAnimations.ANIMATION_LONG_CAST_FINISH;
    }

    @Override
    public boolean checkPreCastConditions(Level level, int spellLevel, LivingEntity entity,
            MagicData playerMagicData) {
        if (!(entity instanceof ServerPlayer player)) {
            return false;
        }
        return SpellSummons.findTarget(player, null) != null && SpellSummons.owned(player).size() >= 2;
    }

    @Override
    public void onCast(Level level, int spellLevel, LivingEntity entity, CastSource castSource,
            MagicData playerMagicData) {
        if (!(level instanceof ServerLevel serverLevel) || !(entity instanceof ServerPlayer player)) {
            return;
        }
        Mob vessel = SpellSummons.findTarget(player, null);
        if (vessel == null) {
            return;
        }
        List<Mob> absorbed = new ArrayList<>(SpellSummons.owned(player));
        absorbed.remove(vessel);
        absorbed.sort(Comparator.comparingDouble(mob -> mob.distanceToSqr(vessel)));
        int limit = SighmonkSpellsConfig.absorbedLimit(spellLevel);
        if (absorbed.size() > limit) {
            absorbed = new ArrayList<>(absorbed.subList(0, limit));
        }
        if (absorbed.isEmpty()) {
            return;
        }

        double health = 0.0D;
        double damage = 0.0D;
        long now = serverLevel.getGameTime();
        for (Mob mob : absorbed) {
            health += mob.getMaxHealth() * TRANSFER_RATIO;
            damage += attackDamage(mob) * TRANSFER_RATIO;
            AllForOneTracker.addTrail(serverLevel,
                    mob.position().add(0.0D, mob.getBbHeight() * 0.6D, 0.0D),
                    vessel.position().add(0.0D, vessel.getBbHeight() * 0.6D, 0.0D), now);
            serverLevel.sendParticles(ParticleTypes.SCULK_SOUL, mob.getX(), mob.getY() + 0.6D,
                    mob.getZ(), 18, 0.3D, 0.5D, 0.3D, 0.02D);
            serverLevel.sendParticles(ParticleTypes.SOUL, mob.getX(), mob.getY() + 0.6D,
                    mob.getZ(), 12, 0.25D, 0.4D, 0.25D, 0.01D);
            SummonManager.removeSummon(mob);
            if (mob.isAlive()) {
                mob.discard();
            }
        }

        removeModifiers(vessel);
        addModifier(vessel, Attributes.MAX_HEALTH, HEALTH_MODIFIER, health);
        addModifier(vessel, Attributes.ATTACK_DAMAGE, DAMAGE_MODIFIER, damage);
        addModifier(vessel, Attributes.SCALE, SCALE_MODIFIER, absorbed.size() * SCALE_STEP);
        vessel.refreshDimensions();
        vessel.setHealth(vessel.getMaxHealth());
        vessel.addEffect(new MobEffectInstance(SighmonkSpellsGear.ALL_FOR_ONE_EFFECT,
                BUFF_TICKS, 0, false, false, true));
        AllForOneTracker.addVessel(vessel, serverLevel.getGameTime() + BUFF_TICKS);

        serverLevel.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, vessel.getX(), vessel.getY() + 1.0D,
                vessel.getZ(), 30, 0.5D, 0.8D, 0.5D, 0.04D);
        serverLevel.playSound(null, vessel.getX(), vessel.getY(), vessel.getZ(),
                SoundEvents.WITHER_AMBIENT, SoundSource.PLAYERS, 0.6F, 1.4F);
        serverLevel.playSound(null, vessel.getX(), vessel.getY(), vessel.getZ(),
                SoundEvents.SOUL_ESCAPE.value(), SoundSource.PLAYERS, 1.0F, 0.8F);
    }

    private static double attackDamage(Mob mob) {
        return mob.getAttribute(Attributes.ATTACK_DAMAGE) == null
                ? 0.0D
                : mob.getAttributeValue(Attributes.ATTACK_DAMAGE);
    }

    private static void addModifier(LivingEntity entity, net.minecraft.core.Holder<Attribute> attribute,
            ResourceLocation id, double amount) {
        AttributeInstance instance = entity.getAttribute(attribute);
        if (instance != null) {
            instance.addTransientModifier(new AttributeModifier(id, amount,
                    AttributeModifier.Operation.ADD_VALUE));
        }
    }

    private static void removeModifiers(LivingEntity entity) {
        removeModifier(entity, Attributes.MAX_HEALTH, HEALTH_MODIFIER);
        removeModifier(entity, Attributes.ATTACK_DAMAGE, DAMAGE_MODIFIER);
        removeModifier(entity, Attributes.SCALE, SCALE_MODIFIER);
    }

    private static void removeModifier(LivingEntity entity, net.minecraft.core.Holder<Attribute> attribute,
            ResourceLocation id) {
        AttributeInstance instance = entity.getAttribute(attribute);
        if (instance != null) {
            instance.removeModifier(id);
        }
    }

}
