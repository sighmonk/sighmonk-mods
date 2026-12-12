package dev.sighmonk.spellsgear.mixin;

import dev.sighmonk.spellsgear.upgrade.SpellUpgrades;
import io.redspace.ironsspellbooks.api.spells.AbstractSpell;
import io.redspace.ironsspellbooks.api.spells.CastSource;
import io.redspace.ironsspellbooks.capabilities.magic.MagicManager;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * The single place Iron's Spells turns a base cooldown into the cooldown a player receives, used by
 * both the cooldown packet and the tooltips.
 */
@Mixin(MagicManager.class)
public abstract class MagicManagerMixin {
    @Inject(
            method = "getEffectiveSpellCooldown(Lio/redspace/ironsspellbooks/api/spells/AbstractSpell;"
                    + "Lnet/minecraft/world/entity/player/Player;"
                    + "Lio/redspace/ironsspellbooks/api/spells/CastSource;)I",
            at = @At("RETURN"), cancellable = true)
    private static void sighmonk$cooldown(AbstractSpell spell, Player player, CastSource source,
            CallbackInfoReturnable<Integer> callback) {
        callback.setReturnValue(SpellUpgrades.applyCooldown(player, spell, callback.getReturnValue()));
    }
}
