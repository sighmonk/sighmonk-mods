package dev.sighmonk.advancements.mixin;

import dev.sighmonk.advancements.client.AdvancementNavigator;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Applies the pending focus to whatever screen the game ended up showing. Hooking {@code setScreen}
 * instead of {@code AdvancementsScreen#init} also covers mods that swap the screen for their own
 * class, like Advancements Reloaded.
 */
@Mixin(Minecraft.class)
public class MinecraftSetScreenMixin {
    @Inject(method = "setScreen(Lnet/minecraft/client/gui/screens/Screen;)V", at = @At("TAIL"))
    private void sighmonk$focusPendingAdvancement(Screen screen, CallbackInfo callback) {
        if (screen != null) {
            AdvancementNavigator.applyPendingFocus(screen);
        }
    }
}
