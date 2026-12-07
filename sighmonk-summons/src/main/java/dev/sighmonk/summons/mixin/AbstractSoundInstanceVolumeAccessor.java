package dev.sighmonk.summons.mixin;

import net.minecraft.client.resources.sounds.AbstractSoundInstance;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(AbstractSoundInstance.class)
public interface AbstractSoundInstanceVolumeAccessor {
    @Accessor("volume")
    float sighmonk$getVolume();

    @Accessor("volume")
    void sighmonk$setVolume(float volume);
}
