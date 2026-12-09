package dev.sighmonk.bosses;

import net.minecraft.world.item.CreativeModeTabs;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;

@EventBusSubscriber(modid = SighmonkBosses.MOD_ID)
public final class ModCreativeTabs {
    @SubscribeEvent
    public static void addItems(BuildCreativeModeTabContentsEvent event) {
        if (!event.getTabKey().equals(CreativeModeTabs.SPAWN_EGGS)) {
            return;
        }
        event.accept(ModEntities.GREEN_BOSS_SPAWN_EGG.get());
        event.accept(ModEntities.BLUE_BOSS_SPAWN_EGG.get());
        event.accept(ModEntities.RED_BOSS_SPAWN_EGG.get());
        event.accept(ModEntities.PURPLE_BOSS_SPAWN_EGG.get());
    }

    private ModCreativeTabs() {
    }
}
