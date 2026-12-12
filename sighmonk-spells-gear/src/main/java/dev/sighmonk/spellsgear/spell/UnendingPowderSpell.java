package dev.sighmonk.spellsgear.spell;

import dev.sighmonk.spellsgear.AttributeBuffs;
import dev.sighmonk.spellsgear.RangedBuff;
import dev.sighmonk.spellsgear.SighmonkSpellsGear;
import io.redspace.ironsspellbooks.api.config.DefaultConfig;
import io.redspace.ironsspellbooks.api.registry.SchoolRegistry;
import io.redspace.ironsspellbooks.api.spells.CastType;
import io.redspace.ironsspellbooks.api.spells.SpellRarity;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import org.jetbrains.annotations.Nullable;

/** Firearm burst utility: shots stop consuming ammunition and cycle slightly faster. */
public final class UnendingPowderSpell extends AbstractRangedBuffSpell {
    private static final ResourceLocation FIRE_RATE =
            AttributeBuffs.attribute("irons_artifice", "fire_rate");
    private static final ResourceLocation FIRE_RATE_MODIFIER =
            AttributeBuffs.modifier("unending_powder_fire_rate");

    private static final List<RangedBuff> MODIFIERS = List.of(
            RangedBuff.multiplied(FIRE_RATE, FIRE_RATE_MODIFIER, 0.0D));

    private static final DefaultConfig CONFIG = new DefaultConfig()
            .setMinRarity(SpellRarity.RARE)
            .setSchoolResource(SchoolRegistry.FIRE_RESOURCE)
            .setMaxLevel(3)
            .setCooldownSeconds(60.0D)
            .setAllowCrafting(true)
            .build();

    public UnendingPowderSpell() {
        super("unending_powder", CONFIG, CastType.INSTANT, SighmonkSpellsGear.UNENDING_POWDER_EFFECT,
                45, 15, 10, 0, 0);
    }

    @Override
    protected List<RangedBuff> buffs(int spellLevel, @Nullable LivingEntity caster) {
        return List.of(MODIFIERS.get(0).withAmount(0.15D * powerScale(spellLevel, caster)));
    }

    @Override
    protected int durationTicks(int spellLevel) {
        return 160 + 20 * (spellLevel - 1);
    }

    @Override
    public List<MutableComponent> getUniqueInfo(int spellLevel, LivingEntity caster) {
        List<MutableComponent> info = new ArrayList<>(super.getUniqueInfo(spellLevel, caster));
        info.add(Component.translatable("spell.sighmonk_spells_gear.unending_powder.effect"));
        return info;
    }

    @Override
    protected void playFeedback(ServerLevel level, LivingEntity caster) {
        level.sendParticles(ParticleTypes.SMOKE, caster.getX(), caster.getY() + 1.0D,
                caster.getZ(), 16, 0.4D, 0.4D, 0.4D, 0.02D);
        level.sendParticles(ParticleTypes.FLAME, caster.getX(), caster.getY() + 1.1D,
                caster.getZ(), 8, 0.3D, 0.3D, 0.3D, 0.01D);
        level.playSound(null, caster.getX(), caster.getY(), caster.getZ(),
                SoundEvents.FIREWORK_ROCKET_BLAST, SoundSource.PLAYERS, 0.5F, 0.7F);
    }

    public static void clear(LivingEntity entity) {
        AttributeBuffs.clear(entity, MODIFIERS);
    }
}
