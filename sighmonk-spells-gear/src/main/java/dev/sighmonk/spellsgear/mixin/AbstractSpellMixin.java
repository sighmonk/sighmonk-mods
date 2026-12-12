package dev.sighmonk.spellsgear.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import dev.sighmonk.spellsgear.unlock.SpellUnlocks;
import dev.sighmonk.spellsgear.upgrade.SpellUpgrades;
import io.redspace.ironsspellbooks.api.spells.AbstractSpell;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Applies the player's per-spell modifiers to Iron's Spells power and cast time, and marks the
 * spells configured in {@code gated_spells} as requiring learning. Mobs and summons are not
 * players, so their spells stay on the base values.
 */
@Mixin(AbstractSpell.class)
public abstract class AbstractSpellMixin {
    @Inject(method = "requiresLearning", at = @At("RETURN"), cancellable = true)
    private void sighmonk$requiresLearning(CallbackInfoReturnable<Boolean> callback) {
        if (!callback.getReturnValue()
                && SpellUnlocks.isGated(((AbstractSpell) (Object) this).getSpellResource())) {
            callback.setReturnValue(true);
        }
    }

    @Inject(method = "getSpellPower(ILnet/minecraft/world/entity/Entity;)F", at = @At("RETURN"), cancellable = true)
    private void sighmonk$spellPower(int level, Entity caster, CallbackInfoReturnable<Float> callback) {
        if (caster instanceof Player player) {
            callback.setReturnValue(SpellUpgrades.applyPower(player, (AbstractSpell) (Object) this,
                    callback.getReturnValue()));
        }
    }

    @Inject(method = "getEffectiveCastTime(ILnet/minecraft/world/entity/LivingEntity;)I",
            at = @At("RETURN"), cancellable = true)
    private void sighmonk$castTime(int level, LivingEntity caster, CallbackInfoReturnable<Integer> callback) {
        if (caster instanceof Player player) {
            callback.setReturnValue(SpellUpgrades.applyCastTime(player, (AbstractSpell) (Object) this,
                    callback.getReturnValue()));
        }
    }

    @ModifyExpressionValue(
            method = "canBeCastedBy(ILio/redspace/ironsspellbooks/api/spells/CastSource;"
                    + "Lio/redspace/ironsspellbooks/api/magic/MagicData;Lnet/minecraft/world/entity/player/Player;)"
                    + "Lio/redspace/ironsspellbooks/api/spells/CastResult;",
            at = @At(value = "INVOKE",
                    target = "Lio/redspace/ironsspellbooks/api/spells/AbstractSpell;getManaCost(I)I"))
    private int sighmonk$effectiveManaCost(int original, @Local(argsOnly = true) Player player) {
        return SpellUpgrades.applyMana(player, (AbstractSpell) (Object) this, original);
    }
}
