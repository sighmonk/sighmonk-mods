package dev.sighmonk.end;

import com.mojang.logging.LogUtils;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import org.slf4j.Logger;

@Mod(SighmonkEnd.MOD_ID)
public final class SighmonkEnd {
    public static final String MOD_ID = "sighmonk_end";
    public static final Logger LOGGER = LogUtils.getLogger();

    public SighmonkEnd(IEventBus modEventBus, ModContainer modContainer) {
        ModBlocks.register(modEventBus);
        ModBlockEntities.register(modEventBus);
        ModItems.register(modEventBus);
        LOGGER.info("Sighmonk End loaded");
    }
}
