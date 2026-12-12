package dev.sighmonk.spellsgear.mixin;

import dev.sighmonk.spellsgear.upgrade.SpellUpgrades;
import io.redspace.ironsspellbooks.api.spells.AbstractSpell;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Iron's mana cost API has no caster parameter. On the client every cost is shown or checked for
 * the local player, so the synced modifiers are applied here to keep scroll, spell wheel and
 * inscription table numbers in step with the server. The thread guard keeps integrated-server
 * calls out.
 */
@Mixin(AbstractSpell.class)
public abstract class AbstractSpellClientMixin {
    @Inject(method = "getManaCost(I)I", at = @At("RETURN"), cancellable = true)
    private void sighmonk$manaCost(int level, CallbackInfoReturnable<Integer> callback) {
        Minecraft minecraft = Minecraft.getInstance();
        if (!minecraft.isSameThread()) {
            return;
        }
        LocalPlayer player = minecraft.player;
        if (player == null) {
            return;
        }
        callback.setReturnValue(SpellUpgrades.applyMana(player, (AbstractSpell) (Object) this,
                callback.getReturnValue()));
    }
}
