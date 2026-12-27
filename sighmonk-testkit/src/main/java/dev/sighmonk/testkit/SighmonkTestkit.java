package dev.sighmonk.testkit;

import com.mojang.logging.LogUtils;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.loading.FMLPaths;
import net.neoforged.neoforge.common.NeoForge;
import org.slf4j.Logger;

@Mod(value = SighmonkTestkit.MOD_ID, dist = Dist.CLIENT)
public final class SighmonkTestkit {
    public static final String MOD_ID = "sighmonk_testkit";
    public static final Logger LOGGER = LogUtils.getLogger();

    public SighmonkTestkit(IEventBus modEventBus, ModContainer modContainer) {
        TestkitConfig config = TestkitConfig.resolve(FMLPaths.GAMEDIR.get());
        if (!config.enabled()) {
            LOGGER.info("Sighmonk Testkit loaded; HTTP control is disabled "
                    + "(set enabled = true in {} or start with -Dsighmonk.testkit=true)", TestkitConfig.CONFIG_FILE);
            return;
        }
        NeoForge.EVENT_BUS.addListener(TestkitChatLog::onChatReceived);
        TestkitHttpServer.start(config);
    }
}
