package dev.sighmonk.summons.mixin;

import dev.sighmonk.summons.SummonSoundFilter;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Catches idle sounds that mods play directly instead of going through the ambient loop.
 * Attack, hurt, death and step sounds do not match the idle patterns.
 */
@Mixin(Entity.class)
public abstract class EntityPlaySoundMixin {
    @Inject(method = "playSound(Lnet/minecraft/sounds/SoundEvent;FF)V", at = @At("HEAD"),
            cancellable = true)
    private void sighmonk$muteOwnedIdle(SoundEvent sound, float volume, float pitch,
            CallbackInfo callback) {
        Entity self = (Entity) (Object) this;
        if (!(self instanceof Mob mob) || !SummonSoundFilter.enabled()
                || !SummonSoundFilter.isIdle(sound)) {
            return;
        }
        if (SummonSoundFilter.isOwned(mob)) {
            callback.cancel();
        }
    }
}
