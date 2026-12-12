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

/** Short burst of arrow and projectile damage for bows, crossbows and thrown weapons. */
public final class PiercingVolleySpell extends AbstractRangedBuffSpell {
    private static final ResourceLocation ARROW_DAMAGE =
            AttributeBuffs.attribute("apothic_attributes", "arrow_damage");
    private static final ResourceLocation PROJECTILE_DAMAGE =
            AttributeBuffs.attribute("apothic_attributes", "projectile_damage");

    private static final ResourceLocation ARROW_DAMAGE_MODIFIER =
            AttributeBuffs.modifier("piercing_volley_arrow_damage");
    private static final ResourceLocation PROJECTILE_DAMAGE_MODIFIER =
            AttributeBuffs.modifier("piercing_volley_projectile_damage");

    private static final List<RangedBuff> MODIFIERS = List.of(
            RangedBuff.multiplied(ARROW_DAMAGE, ARROW_DAMAGE_MODIFIER, 0.0D),
            RangedBuff.multiplied(PROJECTILE_DAMAGE, PROJECTILE_DAMAGE_MODIFIER, 0.0D));

    private static final DefaultConfig CONFIG = new DefaultConfig()
            .setMinRarity(SpellRarity.RARE)
            .setSchoolResource(SchoolRegistry.NATURE_RESOURCE)
            .setMaxLevel(3)
            .setCooldownSeconds(45.0D)
            .setAllowCrafting(true)
            .build();

    public PiercingVolleySpell() {
        super("piercing_volley", CONFIG, CastType.INSTANT, SighmonkSpellsGear.PIERCING_VOLLEY_EFFECT,
                30, 10, 10, 0, 0);
    }

    @Override
    protected List<RangedBuff> buffs(int spellLevel, @Nullable LivingEntity caster) {
        double scale = powerScale(spellLevel, caster);
        double level = spellLevel - 1;
        return List.of(
                MODIFIERS.get(0).withAmount((0.10D + 0.05D * level) * scale),
                MODIFIERS.get(1).withAmount((0.15D + 0.05D * level) * scale));
    }

    @Override
    protected int durationTicks(int spellLevel) {
        return 200;
    }

    @Override
    protected void playFeedback(ServerLevel level, LivingEntity caster) {
        level.sendParticles(ParticleTypes.CRIT, caster.getX(), caster.getY() + 1.2D,
                caster.getZ(), 14, 0.3D, 0.2D, 0.3D, 0.08D);
        level.playSound(null, caster.getX(), caster.getY(), caster.getZ(),
                SoundEvents.ARROW_SHOOT, SoundSource.PLAYERS, 0.9F, 1.2F);
    }

    public static void clear(LivingEntity entity) {
        AttributeBuffs.clear(entity, MODIFIERS);
    }
}
