package dev.sighmonk.advancements.client;

import dev.sighmonk.advancements.AdvancementClientHooks;
import dev.sighmonk.advancements.SighmonkAdvancements;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;

@EventBusSubscriber(modid = SighmonkAdvancements.MOD_ID, value = Dist.CLIENT)
public final class SighmonkAdvancementsClient {
    static {
        AdvancementClientHooks.setEarnedHandler(AdvancementNavigator::recordEarned);
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        AdvancementNavigator.tick();
    }

    private SighmonkAdvancementsClient() {
    }
}
