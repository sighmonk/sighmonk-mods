package dev.sighmonk.spellsgear.effect;

import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;

/** Marker effect that times the All for One buff; the modifiers are removed when it expires. */
public final class AllForOneEffect extends MobEffect {
    public AllForOneEffect() {
        super(MobEffectCategory.BENEFICIAL, 0x8FBF6A);
    }
}
