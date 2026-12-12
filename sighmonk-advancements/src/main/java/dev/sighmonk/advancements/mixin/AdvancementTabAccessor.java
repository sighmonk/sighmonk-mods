// Derived from alchemyyy/InteractiveAchievmentMessages (MIT, Copyright (c) 2026 Alchemyyy).
// Modified for Sighmonk Advancements. See LICENSE and THIRD-PARTY-NOTICES.md.

package dev.sighmonk.advancements.mixin;

import net.minecraft.client.gui.screens.advancements.AdvancementTab;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(AdvancementTab.class)
public interface AdvancementTabAccessor {
    @Accessor("minX")
    int sighmonk$getMinX();

    @Accessor("maxX")
    int sighmonk$getMaxX();

    @Accessor("minY")
    int sighmonk$getMinY();

    @Accessor("maxY")
    int sighmonk$getMaxY();
}
