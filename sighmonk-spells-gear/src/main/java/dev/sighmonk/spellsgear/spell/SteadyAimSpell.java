package dev.sighmonk.spellsgear.spell;

import dev.sighmonk.spellsgear.AttributeBuffs;
import dev.sighmonk.spellsgear.RangedBuff;
import dev.sighmonk.spellsgear.SighmonkSpellsGear;
import io.redspace.ironsspellbooks.api.config.DefaultConfig;
import io.redspace.ironsspellbooks.api.registry.SchoolRegistry;
import io.redspace.ironsspellbooks.api.spells.CastType;
import io.redspace.ironsspellbooks.api.spells.SpellRarity;
import java.util.List;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import org.jetbrains.annotations.Nullable;

/** Firearm buff: tighter spread, faster fire and reload, no in-air accuracy penalty. */
public final class SteadyAimSpell extends AbstractRangedBuffSpell {
    private static final ResourceLocation SPREAD =
            AttributeBuffs.attribute("irons_artifice", "spread");
    private static final ResourceLocation FIRE_RATE =
            AttributeBuffs.attribute("irons_artifice", "fire_rate");
    private static final ResourceLocation RELOAD_SPEED =
            AttributeBuffs.attribute("irons_artifice", "reload_speed_multiplier");
    private static final ResourceLocation IN_AIR_PENALTY =
            AttributeBuffs.attribute("irons_artifice", "in_air_penalty");

    private static final ResourceLocation SPREAD_MODIFIER =
            AttributeBuffs.modifier("steady_aim_spread");
    private static final ResourceLocation FIRE_RATE_MODIFIER =
            AttributeBuffs.modifier("steady_aim_fire_rate");
    private static final ResourceLocation RELOAD_SPEED_MODIFIER =
            AttributeBuffs.modifier("steady_aim_reload_speed");
    private static final ResourceLocation IN_AIR_PENALTY_MODIFIER =
            AttributeBuffs.modifier("steady_aim_in_air_penalty");

    private static final List<RangedBuff> MODIFIERS = List.of(
            RangedBuff.flat(SPREAD, SPREAD_MODIFIER, 0.0D),
            RangedBuff.multiplied(FIRE_RATE, FIRE_RATE_MODIFIER, 0.0D),
            RangedBuff.multiplied(RELOAD_SPEED, RELOAD_SPEED_MODIFIER, 0.0D),
            RangedBuff.flat(IN_AIR_PENALTY, IN_AIR_PENALTY_MODIFIER, 0.0D));

    private static final DefaultConfig CONFIG = new DefaultConfig()
            .setMinRarity(SpellRarity.UNCOMMON)
            .setSchoolResource(SchoolRegistry.EVOCATION_RESOURCE)
            .setMaxLevel(3)
            .setCooldownSeconds(40.0D)
            .setAllowCrafting(true)
            .build();

    public SteadyAimSpell() {
        super("steady_aim", CONFIG, CastType.LONG, SighmonkSpellsGear.STEADY_AIM_EFFECT,
                35, 10, 10, 0, 20);
    }

    @Override
    protected List<RangedBuff> buffs(int spellLevel, @Nullable LivingEntity caster) {
        double scale = powerScale(spellLevel, caster);
        double level = spellLevel - 1;
        return List.of(
                MODIFIERS.get(0).withAmount(-(0.15D + 0.05D * level) * scale),
                MODIFIERS.get(1).withAmount((0.25D + 0.05D * level) * scale),
                MODIFIERS.get(2).withAmount((0.20D + 0.05D * level) * scale),
                MODIFIERS.get(3).withAmount(-0.5D));
    }

    @Override
    protected int durationTicks(int spellLevel) {
        return 400;
    }

    @Override
    protected void playFeedback(ServerLevel level, LivingEntity caster) {
        level.sendParticles(ParticleTypes.ENCHANT, caster.getX(), caster.getY() + 1.0D,
                caster.getZ(), 20, 0.4D, 0.6D, 0.4D, 0.1D);
        level.playSound(null, caster.getX(), caster.getY(), caster.getZ(),
                SoundEvents.CROSSBOW_LOADING_MIDDLE, SoundSource.PLAYERS, 0.9F, 1.2F);
    }

    public static void clear(LivingEntity entity) {
        AttributeBuffs.clear(entity, MODIFIERS);
    }
}
