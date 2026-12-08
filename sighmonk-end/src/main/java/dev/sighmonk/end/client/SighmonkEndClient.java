package dev.sighmonk.end.client;

import dev.sighmonk.end.ModBlockEntities;
import dev.sighmonk.end.SighmonkEnd;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

@EventBusSubscriber(modid = SighmonkEnd.MOD_ID, value = Dist.CLIENT)
public final class SighmonkEndClient {
    @SubscribeEvent
    public static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(ModBlockEntities.DRAGON_CRYSTAL.get(), DragonCrystalRenderer::new);
    }

    private SighmonkEndClient() {
    }
}
