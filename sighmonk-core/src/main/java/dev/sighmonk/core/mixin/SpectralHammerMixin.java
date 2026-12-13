package dev.sighmonk.core.mixin;

import io.redspace.ironsspellbooks.spells.evocation.SpectralHammerSpell;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Nerfs the Spectral Hammer from Iron's Spellbooks 1.21.1-3.16.4 so a good pickaxe stays the
 * better general mining option. Written against {@code irons_spellbooks-1.21.1-3.16.4.jar}.
 *
 * <p>The hammer clears a rectangular prism: {@code (2*radius+1)} blocks wide in the two axes
 * perpendicular to the struck face and {@code depth+1} blocks along the struck face. With
 * default gear (spell power attribute 1.0) {@code getSpellPower(level)} returns {@code level},
 * so in the unmodified spell:</p>
 *
 * <ul>
 *   <li>{@code getRadius(level)} = {@code (int) max(level * 0.5, 1)} → [1, 1, 1, 2, 2]</li>
 *   <li>{@code getDepth(level)} = {@code (int) level} → [1, 2, 3, 4, 5]</li>
 * </ul>
 *
 * <p>The caps below keep level 1 unchanged and roughly halve the top end: radius 2 → 1 and
 * depth 5 → 3. They clamp the final returned values, so spell-power gear cannot push the hammer
 * past them either. Both methods are only consulted from
 * {@link SpectralHammerSpell#onCast}, which runs on the server, so the nerf is
 * server-authoritative.</p>
 */
@Mixin(SpectralHammerSpell.class)
public abstract class SpectralHammerMixin {
    private static final int MAX_RADIUS = 1;
    private static final int MAX_DEPTH = 3;

    @Inject(method = "getRadius", at = @At("RETURN"), cancellable = true)
    private void sighmonk$capRadius(int level, LivingEntity entity, CallbackInfoReturnable<Integer> callback) {
        callback.setReturnValue(Math.min(callback.getReturnValue(), MAX_RADIUS));
    }

    @Inject(method = "getDepth", at = @At("RETURN"), cancellable = true)
    private void sighmonk$capDepth(int level, LivingEntity entity, CallbackInfoReturnable<Integer> callback) {
        callback.setReturnValue(Math.min(callback.getReturnValue(), MAX_DEPTH));
    }
}
