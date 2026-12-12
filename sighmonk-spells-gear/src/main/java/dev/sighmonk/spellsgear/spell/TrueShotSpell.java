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

/** Bow burst utility: draw and shoot much faster for a short window. */
public final class TrueShotSpell extends AbstractRangedBuffSpell {
    private static final ResourceLocation DRAW_SPEED =
            AttributeBuffs.attribute("apothic_attributes", "draw_speed");
    private static final ResourceLocation ARROW_VELOCITY =
            AttributeBuffs.attribute("apothic_attributes", "arrow_velocity");

    private static final ResourceLocation DRAW_SPEED_MODIFIER =
            AttributeBuffs.modifier("true_shot_draw_speed");
    private static final ResourceLocation ARROW_VELOCITY_MODIFIER =
            AttributeBuffs.modifier("true_shot_arrow_velocity");

    private static final List<RangedBuff> MODIFIERS = List.of(
            RangedBuff.multiplied(DRAW_SPEED, DRAW_SPEED_MODIFIER, 0.0D),
            RangedBuff.multiplied(ARROW_VELOCITY, ARROW_VELOCITY_MODIFIER, 0.0D));

    private static final DefaultConfig CONFIG = new DefaultConfig()
            .setMinRarity(SpellRarity.UNCOMMON)
            .setSchoolResource(SchoolRegistry.NATURE_RESOURCE)
            .setMaxLevel(3)
            .setCooldownSeconds(45.0D)
            .setAllowCrafting(true)
            .build();

    public TrueShotSpell() {
        super("true_shot", CONFIG, CastType.INSTANT, SighmonkSpellsGear.TRUE_SHOT_EFFECT,
                30, 10, 10, 0, 0);
    }

    @Override
    protected List<RangedBuff> buffs(int spellLevel, @Nullable LivingEntity caster) {
        double scale = powerScale(spellLevel, caster);
        return List.of(
                MODIFIERS.get(0).withAmount(1.0D * scale),
                MODIFIERS.get(1).withAmount(0.20D * scale));
    }

    @Override
    protected int durationTicks(int spellLevel) {
        return 120;
    }

    @Override
    protected void playFeedback(ServerLevel level, LivingEntity caster) {
        level.sendParticles(ParticleTypes.CRIT, caster.getX(), caster.getY() + 1.2D,
                caster.getZ(), 12, 0.3D, 0.2D, 0.3D, 0.08D);
        level.playSound(null, caster.getX(), caster.getY(), caster.getZ(),
                SoundEvents.CROSSBOW_LOADING_END, SoundSource.PLAYERS, 0.9F, 1.8F);
    }

    public static void clear(LivingEntity entity) {
        AttributeBuffs.clear(entity, MODIFIERS);
    }
}
