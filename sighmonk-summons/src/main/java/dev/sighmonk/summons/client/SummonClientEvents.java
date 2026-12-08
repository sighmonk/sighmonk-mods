package dev.sighmonk.summons.client;

import com.mojang.blaze3d.platform.InputConstants;
import dev.sighmonk.summons.SighmonkSummons;
import net.minecraft.client.KeyMapping;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;
import net.neoforged.neoforge.client.settings.KeyConflictContext;
import net.neoforged.neoforge.client.settings.KeyModifier;
import org.lwjgl.glfw.GLFW;

@EventBusSubscriber(modid = SighmonkSummons.MOD_ID, value = Dist.CLIENT)
public final class SummonClientEvents {
    static {
        dev.sighmonk.summons.SummonClientHooks.setStateHandler(SummonClientState::update);
        dev.sighmonk.summons.SummonClientHooks.setRosterHandler(SummonClientRoster::handle);
        dev.sighmonk.summons.SummonClientHooks.setDetailHandler(SummonClientRoster::handleDetail);
        dev.sighmonk.summons.SummonClientHooks.setSettingsHandler(SummonClientSettings::handle);
    }

    public static final KeyMapping ORDERS_KEY = new KeyMapping(
            "key.sighmonk_summons.orders",
            KeyConflictContext.IN_GAME,
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_V,
            "key.categories.sighmonk_summons");

    public static final KeyMapping ROSTER_KEY = new KeyMapping(
            "key.sighmonk_summons.roster",
            KeyConflictContext.IN_GAME,
            KeyModifier.ALT,
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_V,
            "key.categories.sighmonk_summons");

    @SubscribeEvent
    public static void registerKeys(RegisterKeyMappingsEvent event) {
        event.register(ORDERS_KEY);
        event.register(ROSTER_KEY);
    }

    @SubscribeEvent
    public static void registerOverlays(RegisterGuiLayersEvent event) {
        event.registerAboveAll(SummonWheelOverlay.id("summon_wheel"), SummonWheelOverlay.INSTANCE);
        event.registerAbove(VanillaGuiLayers.HOTBAR, SummonWheelOverlay.id("summon_hud"),
                SummonHudOverlay.INSTANCE);
    }

    @SubscribeEvent
    public static void onInteraction(InputEvent.InteractionKeyMappingTriggered event) {
        if (SummonWheelOverlay.INSTANCE.isActive() && (event.isAttack() || event.isUseItem())) {
            event.setSwingHand(false);
            event.setCanceled(true);
        }
    }

    private SummonClientEvents() {
    }
}
