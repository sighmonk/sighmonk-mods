package dev.sighmonk.gear;

import com.mojang.logging.LogUtils;
import dev.sighmonk.gear.unlock.ItemUnlockReward;
import dev.sighmonk.gear.unlock.ItemUnlocks;
import net.minecraft.world.item.CreativeModeTabs;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.registries.DeferredItem;
import org.slf4j.Logger;

@Mod(SighmonkGear.MOD_ID)
public final class SighmonkGear {
    public static final String MOD_ID = "sighmonk_gear";
    public static final Logger LOGGER = LogUtils.getLogger();

    public SighmonkGear(IEventBus modEventBus, ModContainer modContainer) {
        ModItems.register(modEventBus);
        ItemUnlocks.register(modEventBus);
        modEventBus.addListener(this::addCreative);
        if (ModList.get().isLoaded("puffish_skills")) {
            ItemUnlockReward.register();
            LOGGER.info("Signature spellbook skill reward enabled");
        }
        LOGGER.info("Sighmonk Gear loaded");
    }

    private void addCreative(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() != CreativeModeTabs.COMBAT) {
            return;
        }
        for (DeferredItem<SignatureSpellBook> book : ModItems.BOOKS) {
            event.accept(book.get());
        }
    }
}
