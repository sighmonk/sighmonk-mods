package dev.sighmonk.tokens.client;

import dev.sighmonk.tokens.ModMenus;
import dev.sighmonk.tokens.SighmonkTokens;
import dev.sighmonk.tokens.TokenClientHooks;
import net.minecraft.client.Minecraft;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;

@EventBusSubscriber(modid = SighmonkTokens.MOD_ID, value = Dist.CLIENT)
public final class SighmonkTokensClient {
    @SubscribeEvent
    public static void registerScreens(RegisterMenuScreensEvent event) {
        event.register(ModMenus.SKILL_TOKEN.get(), TokenScreen::new);
    }

    @SubscribeEvent
    public static void clientSetup(FMLClientSetupEvent event) {
        TokenClientHooks.setUpdateHandler(payload -> {
            if (Minecraft.getInstance().screen instanceof TokenScreen screen) {
                screen.applyData(payload.rows(), payload.heldCount());
            }
        });
    }

    private SighmonkTokensClient() {
    }
}
