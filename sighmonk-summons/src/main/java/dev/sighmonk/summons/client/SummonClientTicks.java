package dev.sighmonk.summons.client;

import dev.sighmonk.summons.SighmonkSummons;
import net.minecraft.client.Minecraft;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;

@EventBusSubscriber(modid = SighmonkSummons.MOD_ID, value = Dist.CLIENT)
public final class SummonClientTicks {
    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        SummonClientState.tick();
        while (SummonClientEvents.ROSTER_KEY.consumeClick()) {
            if (dev.sighmonk.summons.SummonConfig.SMART_MODE_ENABLED.get()) {
                SummonClientRoster.open();
            }
        }
        SummonWheelOverlay.INSTANCE.handleKey(Minecraft.getInstance());
    }

    private SummonClientTicks() {
    }
}
