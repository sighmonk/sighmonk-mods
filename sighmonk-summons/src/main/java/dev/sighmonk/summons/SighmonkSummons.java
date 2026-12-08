package dev.sighmonk.summons;

import com.mojang.logging.LogUtils;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import org.slf4j.Logger;

@Mod(SighmonkSummons.MOD_ID)
public final class SighmonkSummons {
    public static final String MOD_ID = "sighmonk_summons";
    public static final Logger LOGGER = LogUtils.getLogger();

    public SighmonkSummons(IEventBus modEventBus, ModContainer modContainer) {
        modContainer.registerConfig(ModConfig.Type.COMMON, SummonConfig.SPEC);
        modContainer.registerConfig(ModConfig.Type.CLIENT, SummonClientConfig.SPEC);
        ModAttributes.register(modEventBus);
        ModItems.register(modEventBus);
        modEventBus.addListener(SummonNetwork::register);
        LOGGER.info("Sighmonk Summons loaded");
    }
}
