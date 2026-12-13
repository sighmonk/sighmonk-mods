package dev.sighmonk.bosses.end.client;

import dev.sighmonk.bosses.SighmonkBosses;
import dev.sighmonk.bosses.end.DragonPhaseClientHooks;
import dev.sighmonk.bosses.end.ModBlockEntities;
import dev.sighmonk.bosses.end.RebornBossBridge;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.CustomizeGuiOverlayEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;

@EventBusSubscriber(modid = SighmonkBosses.MOD_ID, value = Dist.CLIENT)
public final class SighmonkEndClient {
    static {
        DragonPhaseClientHooks.setHandler(DragonBarOverlay.INSTANCE::update);
    }

    @SubscribeEvent
    public static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(ModBlockEntities.DRAGON_CRYSTAL.get(), DragonCrystalRenderer::new);
    }

    @SubscribeEvent
    public static void registerOverlays(RegisterGuiLayersEvent event) {
        event.registerAbove(VanillaGuiLayers.BOSS_OVERLAY, DragonBarOverlay.id("dragon_bar"),
                DragonBarOverlay.INSTANCE);
    }

    /**
     * The reborn dragon gets its own phase bar, so the plain Fiw Bosses bar it normally draws is
     * hidden. Only the event whose name is the reborn dragon is cancelled; the apocalypse bosses,
     * the eye bosses and the vanilla dragon respawn keep their vanilla bars.
     */
    @SubscribeEvent
    public static void hideFiwDragonBar(CustomizeGuiOverlayEvent.BossEventProgress event) {
        if (RebornBossBridge.isRebornName(event.getBossEvent().getName())) {
            event.setCanceled(true);
        }
    }

    private SighmonkEndClient() {
    }
}
