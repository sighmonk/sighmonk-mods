package dev.sighmonk.bosses.client;

import dev.sighmonk.bosses.ApocalypseBoss;
import dev.sighmonk.bosses.SighmonkBosses;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.DefaultedEntityGeoModel;

/**
 * Resolves geo/entity/<boss>.geo.json, animations/entity/<boss>.animation.json and
 * textures/entity/<boss>.png from the boss id.
 */
public class BossGeoModel<T extends ApocalypseBoss> extends DefaultedEntityGeoModel<T> {
    public BossGeoModel(String bossId) {
        super(ResourceLocation.fromNamespaceAndPath(SighmonkBosses.MOD_ID, bossId));
    }
}
