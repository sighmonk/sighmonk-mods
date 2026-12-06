package dev.sighmonk.core;

import org.slf4j.Logger;

import com.mojang.logging.LogUtils;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;

@Mod(SighmonkCore.MOD_ID)
public final class SighmonkCore {
    public static final String MOD_ID = "sighmonk_core";
    public static final Logger LOGGER = LogUtils.getLogger();

    public SighmonkCore(IEventBus modEventBus, ModContainer modContainer) {
        LOGGER.info("Sighmonk Core loaded");
    }
}
