// Derived from alchemyyy/InteractiveAchievmentMessages (MIT, Copyright (c) 2026 Alchemyyy).
// Modified for Sighmonk Advancements. See LICENSE and THIRD-PARTY-NOTICES.md.

package dev.sighmonk.advancements;

import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;

/**
 * The click action on an announcement is a private command that the client intercepts. The
 * command is registered on the server so a client without this mod sees a no-op instead of a
 * Brigadier error.
 */
public final class AdvancementClickHelper {
    public static final String COMMAND = SighmonkAdvancements.MOD_ID + " open ";

    private AdvancementClickHelper() {
    }

    public static MutableComponent makeClickable(MutableComponent component, AdvancementHolder advancement) {
        return component.setStyle(component.getStyle()
                .withClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, COMMAND + advancement.id())));
    }

    public static boolean isOpenCommand(String value) {
        return value != null && value.startsWith(COMMAND);
    }

    public static ResourceLocation parseAdvancementId(String value) {
        if (!isOpenCommand(value)) {
            return null;
        }
        return ResourceLocation.tryParse(value.substring(COMMAND.length()).trim());
    }
}
