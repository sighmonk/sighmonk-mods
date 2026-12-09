package dev.sighmonk.bosses.client;

import dev.sighmonk.bosses.ApocalypseBoss;
import dev.sighmonk.bosses.BossArchetype;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

public class BossRenderer<T extends ApocalypseBoss> extends GeoEntityRenderer<T> {
    public BossRenderer(EntityRendererProvider.Context context, BossArchetype archetype) {
        super(context, new BossGeoModel<T>(archetype.id()));
        this.shadowRadius = 1.0F;
    }
}
