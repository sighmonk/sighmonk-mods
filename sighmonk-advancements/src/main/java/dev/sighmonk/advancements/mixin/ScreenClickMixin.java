// Derived from alchemyyy/InteractiveAchievmentMessages (MIT, Copyright (c) 2026 Alchemyyy).
// Modified for Sighmonk Advancements. See LICENSE and THIRD-PARTY-NOTICES.md.

package dev.sighmonk.advancements.mixin;

import dev.sighmonk.advancements.client.AdvancementNavigator;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Style;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Consumes the private click action before vanilla turns it into a chat command, so a click
 * never leaves the client.
 */
@Mixin(Screen.class)
public class ScreenClickMixin {
    @Inject(method = "handleComponentClicked(Lnet/minecraft/network/chat/Style;)Z", at = @At("HEAD"),
            cancellable = true)
    private void sighmonk$handleAdvancementClick(Style style, CallbackInfoReturnable<Boolean> callback) {
        if (style == null) {
            return;
        }

        ClickEvent event = style.getClickEvent();
        if (event != null && AdvancementNavigator.handleClickValue(event.getValue())) {
            callback.setReturnValue(true);
        }
    }
}
