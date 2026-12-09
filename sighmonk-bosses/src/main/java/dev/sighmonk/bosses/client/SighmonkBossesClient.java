package dev.sighmonk.bosses.client;

import dev.sighmonk.bosses.BossArchetype;
import dev.sighmonk.bosses.ModEntities;
import dev.sighmonk.bosses.SighmonkBosses;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

@EventBusSubscriber(modid = SighmonkBosses.MOD_ID, value = Dist.CLIENT)
public final class SighmonkBossesClient {
    @SubscribeEvent
    public static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(ModEntities.GREEN_BOSS.get(), ctx -> new BossRenderer<>(ctx, BossArchetype.MELEE));
        event.registerEntityRenderer(ModEntities.BLUE_BOSS.get(), ctx -> new BossRenderer<>(ctx, BossArchetype.RANGER));
        event.registerEntityRenderer(ModEntities.RED_BOSS.get(), ctx -> new BossRenderer<>(ctx, BossArchetype.MAGE));
        event.registerEntityRenderer(ModEntities.PURPLE_BOSS.get(), ctx -> new BossRenderer<>(ctx, BossArchetype.SUMMONER));
    }

    private SighmonkBossesClient() {
    }
}
