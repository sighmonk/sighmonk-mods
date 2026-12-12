package dev.sighmonk.spellsgear.mixin;

import io.redspace.ironsspellbooks.api.magic.LearnedSpellData;
import io.redspace.ironsspellbooks.capabilities.magic.SyncedSpellData;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Iron's Spells has no per-spell forget, so the learned set is reached directly. */
@Mixin(SyncedSpellData.class)
public interface SyncedSpellDataAccessor {
    @Accessor("learnedSpellData")
    LearnedSpellData sighmonk$learnedSpellData();
}
