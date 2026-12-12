package dev.sighmonk.bosses.end.client;

import dev.sighmonk.bosses.end.ModBlockEntities;
import dev.sighmonk.bosses.SighmonkBosses;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

@EventBusSubscriber(modid = SighmonkBosses.MOD_ID, value = Dist.CLIENT)
public final class SighmonkEndClient {
    @SubscribeEvent
    public static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(ModBlockEntities.DRAGON_CRYSTAL.get(), DragonCrystalRenderer::new);
    }

    private SighmonkEndClient() {
    }
}
