package dev.sighmonk.core.mixin;

import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.resources.ResourceLocation;
import net.puffish.skillsmod.client.data.ClientCategoryData;
import net.puffish.skillsmod.client.gui.SkillsScreen;
import org.slf4j.Logger;
import com.mojang.logging.LogUtils;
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
 *
 * <p>Pufferfish Skills is an optional dependency and this config uses {@code defaultRequire: 0},
 * so a failed injection is silent by design. The log lines below make a silent no-op
 * distinguishable from "it still clips".</p>
 */
@Mixin(SkillsScreen.class)
public abstract class SkillsScreenMixin {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final Set<ResourceLocation> FITTED_CATEGORIES = ConcurrentHashMap.newKeySet();

    @Shadow
    private float minScale;

    @Shadow
    private float maxScale;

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
            if (!FITTED_CATEGORIES.add(id)) {
                return;
            }
            float fit = minScale;
            if (!Float.isFinite(fit) || fit <= 0.0f) {
                LOGGER.debug("[sighmonk] skill tree {} has unusable fit scale {}", id, fit);
                return;
            }
            if (fit > maxScale) {
                LOGGER.info("[sighmonk] skill tree {} not fitted: fit scale {} exceeds max scale {}", id, fit, maxScale);
                return;
            }
            optActiveCategoryData.ifPresent(data -> {
                applyChangesWithLimits(data.getX(), data.getY(), fit, data);
                LOGGER.info("[sighmonk] fitted skill tree {} at scale {}", id, fit);
            });
        });
    }
}
