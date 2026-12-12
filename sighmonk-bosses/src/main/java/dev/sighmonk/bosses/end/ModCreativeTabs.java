package dev.sighmonk.bosses.end;

import dev.sighmonk.bosses.SighmonkBosses;

import net.minecraft.world.item.CreativeModeTabs;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;

@EventBusSubscriber(modid = SighmonkBosses.MOD_ID)
public final class ModCreativeTabs {
    @SubscribeEvent
    public static void addItems(BuildCreativeModeTabContentsEvent event) {
        if (!event.getTabKey().equals(CreativeModeTabs.FUNCTIONAL_BLOCKS)) {
            return;
        }
        for (DragonCrystalColor color : DragonCrystalColor.values()) {
            event.accept(ModItems.get(color).get());
        }
    }

    private ModCreativeTabs() {
    }
}
