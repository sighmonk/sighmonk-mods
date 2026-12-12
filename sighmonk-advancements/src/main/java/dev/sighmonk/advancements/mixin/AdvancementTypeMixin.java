// Derived from alchemyyy/InteractiveAchievmentMessages (MIT, Copyright (c) 2026 Alchemyyy).
// Modified for Sighmonk Advancements. See LICENSE and THIRD-PARTY-NOTICES.md.

package dev.sighmonk.advancements.mixin;

import dev.sighmonk.advancements.AdvancementClickHelper;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.advancements.AdvancementType;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Every announcement, vanilla broadcast or local line, is built here. */
@Mixin(AdvancementType.class)
public class AdvancementTypeMixin {
    @Inject(method = "createAnnouncement", at = @At("RETURN"), cancellable = true)
    private void sighmonk$makeAnnouncementClickable(AdvancementHolder advancement, ServerPlayer player,
                                                    CallbackInfoReturnable<MutableComponent> callback) {
        MutableComponent component = callback.getReturnValue();
        if (component != null) {
            callback.setReturnValue(AdvancementClickHelper.makeClickable(component, advancement));
        }
    }
}
