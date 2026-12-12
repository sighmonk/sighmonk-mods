package dev.sighmonk.spellsgear.effect;

import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;

/** Marker effect that times a ranged buff; modifiers are removed when it expires. */
public final class RangedBuffEffect extends MobEffect {
    public RangedBuffEffect(int color) {
        super(MobEffectCategory.BENEFICIAL, color);
    }
}
