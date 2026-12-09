package dev.sighmonk.bosses;

import com.mojang.logging.LogUtils;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import org.slf4j.Logger;

@Mod(SighmonkBosses.MOD_ID)
public final class SighmonkBosses {
    public static final String MOD_ID = "sighmonk_bosses";
    public static final Logger LOGGER = LogUtils.getLogger();

    public SighmonkBosses(IEventBus modEventBus, ModContainer modContainer) {
        ModEntities.register(modEventBus);
        modEventBus.addListener(ModEntities::registerAttributes);
        LOGGER.info("Sighmonk Bosses loaded");
    }
}
