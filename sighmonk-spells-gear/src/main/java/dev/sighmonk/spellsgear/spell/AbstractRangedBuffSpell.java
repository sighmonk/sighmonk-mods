package dev.sighmonk.spellsgear.spell;

import dev.sighmonk.spellsgear.AttributeBuffs;
import dev.sighmonk.spellsgear.RangedBuff;
import dev.sighmonk.spellsgear.SighmonkSpellsGear;
import dev.sighmonk.spellsgear.effect.RangedBuffEffect;
import io.redspace.ironsspellbooks.api.config.DefaultConfig;
import io.redspace.ironsspellbooks.api.magic.MagicData;
import io.redspace.ironsspellbooks.api.spells.AbstractSpell;
import io.redspace.ironsspellbooks.api.spells.CastSource;
import io.redspace.ironsspellbooks.api.spells.CastType;
import io.redspace.ironsspellbooks.api.spells.SpellAnimations;
import io.redspace.ironsspellbooks.api.util.AnimationHolder;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.registries.DeferredHolder;
import org.jetbrains.annotations.Nullable;

/** Shared cast, tooltip and effect plumbing for self buffs built on attribute modifiers. */
public abstract class AbstractRangedBuffSpell extends AbstractSpell {
    private final String path;
    private final DefaultConfig config;
    private final CastType castType;
    private final DeferredHolder<MobEffect, RangedBuffEffect> effect;

    protected AbstractRangedBuffSpell(String path, DefaultConfig config, CastType castType,
            DeferredHolder<MobEffect, RangedBuffEffect> effect, int baseManaCost, int manaCostPerLevel,
            int baseSpellPower, int spellPowerPerLevel, int castTime) {
        this.path = path;
        this.config = config;
        this.castType = castType;
        this.effect = effect;
        this.baseManaCost = baseManaCost;
        this.manaCostPerLevel = manaCostPerLevel;
        this.baseSpellPower = baseSpellPower;
        this.spellPowerPerLevel = spellPowerPerLevel;
        this.castTime = castTime;
    }

    @Override
    public ResourceLocation getSpellResource() {
        return ResourceLocation.fromNamespaceAndPath(SighmonkSpellsGear.MOD_ID, path);
    }

    @Override
    public DefaultConfig getDefaultConfig() {
        return config;
    }

    @Override
    public CastType getCastType() {
        return castType;
    }

    @Override
    public AnimationHolder getCastStartAnimation() {
        return castType == CastType.LONG
                ? SpellAnimations.SELF_CAST_ANIMATION
                : SpellAnimations.ANIMATION_INSTANT_CAST;
    }

    @Override
    public AnimationHolder getCastFinishAnimation() {
        return castType == CastType.LONG
                ? SpellAnimations.ANIMATION_LONG_CAST_FINISH
                : SpellAnimations.ANIMATION_INSTANT_CAST;
    }

    @Override
    public void onCast(Level level, int spellLevel, LivingEntity entity, CastSource castSource,
            MagicData playerMagicData) {
        if (!(level instanceof ServerLevel serverLevel)) {
            return;
        }
        AttributeBuffs.apply(entity, buffs(spellLevel, entity));
        entity.addEffect(new MobEffectInstance(effect, durationTicks(spellLevel), 0,
                false, false, true));
        playFeedback(serverLevel, entity);
    }

    @Override
    public List<MutableComponent> getUniqueInfo(int spellLevel, LivingEntity caster) {
        List<MutableComponent> info = new ArrayList<>();
        info.add(Component.translatable("ui.irons_spellbooks.duration",
                Math.max(1, durationTicks(spellLevel) / 20)));
        for (RangedBuff buff : buffs(spellLevel, caster)) {
            info.add(Component.literal(format(buff)).append(" ").append(attributeName(buff)));
        }
        return info;
    }

    /** Buffs for the given level, with values already scaled by spell power. */
    protected abstract List<RangedBuff> buffs(int spellLevel, @Nullable LivingEntity caster);

    /** Total effect duration in ticks. */
    protected abstract int durationTicks(int spellLevel);

    protected abstract void playFeedback(ServerLevel level, LivingEntity caster);

    /** Multiplier from spell power gear and school affinity, normalised to 1.0 at base power. */
    protected double powerScale(int spellLevel, @Nullable LivingEntity caster) {
        double base = Math.max(1.0D, baseSpellPower + spellPowerPerLevel * (spellLevel - 1));
        return caster == null ? 1.0D : getSpellPower(spellLevel, caster) / base;
    }

    private static String format(RangedBuff buff) {
        if (buff.operation() == AttributeModifier.Operation.ADD_VALUE) {
            return String.format(Locale.ROOT, "%+.2f", buff.amount());
        }
        return String.format(Locale.ROOT, "%+.0f%%", buff.amount() * 100.0D);
    }

    private static Component attributeName(RangedBuff buff) {
        return BuiltInRegistries.ATTRIBUTE.getHolder(buff.attribute())
                .<Component>map(holder -> Component.translatable(holder.value().getDescriptionId()))
                .orElseGet(() -> Component.literal(buff.attribute().getPath()));
    }
}
