package dev.sighmonk.summons.mixin;

import dev.sighmonk.summons.SummonSoundFilter;
import net.minecraft.world.entity.Mob;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Drops the ambient loop of owned summons and pets before it is broadcast to any client.
 * Every vanilla-derived mob routes its idle sound through this method, including modded
 * overrides of {@code getAmbientSound}.
 */
@Mixin(Mob.class)
public abstract class MobAmbientSoundMixin {
    @Inject(method = "playAmbientSound", at = @At("HEAD"), cancellable = true)
    private void sighmonk$muteOwnedAmbient(CallbackInfo callback) {
        Mob mob = (Mob) (Object) this;
        if (SummonSoundFilter.enabled() && SummonSoundFilter.isOwned(mob)) {
            callback.cancel();
        }
    }
}
