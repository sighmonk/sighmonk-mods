package dev.sighmonk.tokens;

import com.mojang.logging.LogUtils;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.CreativeModeTabs;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import org.slf4j.Logger;

@Mod(SighmonkTokens.MOD_ID)
public final class SighmonkTokens {
    public static final String MOD_ID = "sighmonk_tokens";
    public static final Logger LOGGER = LogUtils.getLogger();

    /** Pufferfish points source every allocation is booked under. */
    public static final ResourceLocation POINTS_SOURCE =
            ResourceLocation.fromNamespaceAndPath(MOD_ID, "skill_token");

    public SighmonkTokens(IEventBus modEventBus, ModContainer modContainer) {
        TokenConfig.load();
        ModItems.register(modEventBus);
        ModMenus.register(modEventBus);
        modEventBus.addListener(TokenNetwork::register);
        modEventBus.addListener(this::addCreative);
        LOGGER.info("Sighmonk Tokens loaded");
    }

    private void addCreative(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.INGREDIENTS) {
            event.accept(ModItems.SKILL_TOKEN.get());
            event.accept(ModItems.DRAGON_TOKEN.get());
        }
    }
}
