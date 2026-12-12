package dev.sighmonk.advancements.mixin;

import dev.sighmonk.advancements.client.AdvancementNavigator;
import net.minecraft.client.gui.screens.advancements.AdvancementsScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Focuses the last earned advancement on a screen the player opened. Runs at the end of
 * {@code init} so the tab list and the default tab already exist.
 */
@Mixin(AdvancementsScreen.class)
public abstract class AdvancementsScreenFocusMixin {
    @Inject(method = "init()V", at = @At("TAIL"))
    private void sighmonk$focusPendingAdvancement(CallbackInfo callback) {
        AdvancementNavigator.applyPendingFocus((AdvancementsScreen) (Object) this);
    }
}
