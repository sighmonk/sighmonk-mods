package dev.sighmonk.core.mixin;

import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.resources.ResourceLocation;
import net.puffish.skillsmod.client.data.ClientCategoryData;
import net.puffish.skillsmod.client.gui.SkillsScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Pufferfish Skills 0.19.2 opens a category at scale 1.0, so a tree wider than the screen is
 * clipped instead of fitted. The first time a category becomes active, set its scale to the
 * fit value {@code minScale} once, then leave the view alone so manual zoom, pan and point
 * allocation keep whatever the player set.
 */
@Mixin(SkillsScreen.class)
public abstract class SkillsScreenMixin {
    private static final Set<ResourceLocation> FITTED_CATEGORIES = ConcurrentHashMap.newKeySet();

    @Shadow
    private float minScale;

    @Shadow
    private Optional<ClientCategoryData> optActiveCategoryData;

    @Shadow
    private Optional<ResourceLocation> optActiveCategoryId;

    @Shadow
    private void applyChangesWithLimits(int x, int y, float scale, ClientCategoryData data) {
    }

    @Inject(method = "syncCategory", at = @At("TAIL"))
    private void sighmonk$fitCategoryOnFirstOpen(CallbackInfo callback) {
        optActiveCategoryId.ifPresent(id -> {
            if (FITTED_CATEGORIES.add(id)) {
                optActiveCategoryData.ifPresent(data ->
                        applyChangesWithLimits(data.getX(), data.getY(), minScale, data));
            }
        });
    }
}
