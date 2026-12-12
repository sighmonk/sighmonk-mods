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

/** Bow and crossbow buff: more arrow damage, arrow speed and draw speed. */
public final class MarksmansFocusSpell extends AbstractRangedBuffSpell {
    private static final ResourceLocation ARROW_DAMAGE =
            AttributeBuffs.attribute("apothic_attributes", "arrow_damage");
    private static final ResourceLocation ARROW_VELOCITY =
            AttributeBuffs.attribute("apothic_attributes", "arrow_velocity");
    private static final ResourceLocation DRAW_SPEED =
            AttributeBuffs.attribute("apothic_attributes", "draw_speed");

    private static final ResourceLocation ARROW_DAMAGE_MODIFIER =
            AttributeBuffs.modifier("marksmans_focus_arrow_damage");
    private static final ResourceLocation ARROW_VELOCITY_MODIFIER =
            AttributeBuffs.modifier("marksmans_focus_arrow_velocity");
    private static final ResourceLocation DRAW_SPEED_MODIFIER =
            AttributeBuffs.modifier("marksmans_focus_draw_speed");

    private static final List<RangedBuff> MODIFIERS = List.of(
            RangedBuff.multiplied(ARROW_DAMAGE, ARROW_DAMAGE_MODIFIER, 0.0D),
            RangedBuff.multiplied(ARROW_VELOCITY, ARROW_VELOCITY_MODIFIER, 0.0D),
            RangedBuff.multiplied(DRAW_SPEED, DRAW_SPEED_MODIFIER, 0.0D));

    private static final DefaultConfig CONFIG = new DefaultConfig()
            .setMinRarity(SpellRarity.UNCOMMON)
            .setSchoolResource(SchoolRegistry.NATURE_RESOURCE)
            .setMaxLevel(3)
            .setCooldownSeconds(40.0D)
            .setAllowCrafting(true)
            .build();

    public MarksmansFocusSpell() {
        super("marksmans_focus", CONFIG, CastType.LONG, SighmonkSpellsGear.MARKSMANS_FOCUS_EFFECT,
                35, 10, 10, 0, 20);
    }

    @Override
    protected List<RangedBuff> buffs(int spellLevel, @Nullable LivingEntity caster) {
        double scale = powerScale(spellLevel, caster);
        double level = spellLevel - 1;
        return List.of(
                MODIFIERS.get(0).withAmount((0.15D + 0.05D * level) * scale),
                MODIFIERS.get(1).withAmount((0.10D + 0.025D * level) * scale),
                MODIFIERS.get(2).withAmount((0.20D + 0.05D * level) * scale));
    }

    @Override
    protected int durationTicks(int spellLevel) {
        return (20 + 5 * (spellLevel - 1)) * 20;
    }

    @Override
    protected void playFeedback(ServerLevel level, LivingEntity caster) {
        level.sendParticles(ParticleTypes.CRIT, caster.getX(), caster.getY() + 1.0D,
                caster.getZ(), 18, 0.5D, 0.7D, 0.5D, 0.02D);
        level.playSound(null, caster.getX(), caster.getY(), caster.getZ(),
                SoundEvents.CROSSBOW_LOADING_END, SoundSource.PLAYERS, 0.9F, 1.4F);
    }

    public static void clear(LivingEntity entity) {
        AttributeBuffs.clear(entity, MODIFIERS);
    }
}
