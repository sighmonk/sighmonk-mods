package dev.sighmonk.spellsgear.effect;

import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;

/** Marker effect that times the Taunt buff; the health bonus is removed when it expires. */
public final class TauntEffect extends MobEffect {
    public TauntEffect() {
        super(MobEffectCategory.BENEFICIAL, 0xD98A4A);
    }
}
