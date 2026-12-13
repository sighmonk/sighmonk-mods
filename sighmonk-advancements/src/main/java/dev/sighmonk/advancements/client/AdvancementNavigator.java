// Derived from alchemyyy/InteractiveAchievmentMessages (MIT, Copyright (c) 2026 Alchemyyy).
// Modified for Sighmonk Advancements. See LICENSE and THIRD-PARTY-NOTICES.md.

package dev.sighmonk.advancements.client;

import dev.sighmonk.advancements.AdvancementClickHelper;
import dev.sighmonk.advancements.AdvancementConfig;
import dev.sighmonk.advancements.SighmonkAdvancements;
import dev.sighmonk.advancements.mixin.AdvancementTabAccessor;
import dev.sighmonk.advancements.mixin.AdvancementsScreenAccessor;
import dev.sighmonk.advancements.mixin.ClientAdvancementsAccessor;
import net.minecraft.advancements.Advancement;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.advancements.AdvancementNode;
import net.minecraft.advancements.AdvancementProgress;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.advancements.AdvancementTab;
import net.minecraft.client.gui.screens.advancements.AdvancementWidget;
import net.minecraft.client.gui.screens.advancements.AdvancementsScreen;
import net.minecraft.client.multiplayer.ClientAdvancements;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

/**
 * Opens the advancements screen on a clicked announcement and focuses the last earned
 * advancement when the player opens the screen themselves. The screen is never opened by the mod
 * on its own.
 */
public final class AdvancementNavigator {
    /**
     * Drawn instead of the real progress while the entry flashes. A percent above 100 makes the
     * completion bar overflow, which is what reads as a flash.
     */
    private static final AdvancementProgress DONE_PROGRESS = new AdvancementProgress() {
        @Override
        public boolean isDone() {
            return true;
        }

        @Override
        public float getPercent() {
            return 105.0F;
        }
    };
    private static final AdvancementProgress NO_PROGRESS = new AdvancementProgress();

    private static ClientAdvancements.Listener listener;
    private static AdvancementNode flashing;
    private static AdvancementProgress originalProgress;
    private static ResourceLocation pendingId;
    private static boolean pendingFocus;
    private static int counter;

    private AdvancementNavigator() {
    }

    /** @return true when the click value belonged to this mod and was consumed. */
    public static boolean handleClickValue(String value) {
        if (!AdvancementClickHelper.isOpenCommand(value)) {
            return false;
        }

        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null || minecraft.player.connection == null) {
            return false;
        }

        ResourceLocation id = AdvancementClickHelper.parseAdvancementId(value);
        if (id == null) {
            return true;
        }

        ClientAdvancements advancements = minecraft.player.connection.getAdvancements();

        clearPending();
        minecraft.setScreen(openScreen(advancements));

        // Another mod may still swap the screen for its own, so focus whatever the game
        // actually opened, not the object we just built.
        Screen screen = minecraft.screen;
        if (screen != null) {
            focus(screen, advancements, id);
        }
        return true;
    }

    private static Screen openScreen(ClientAdvancements advancements) {
        Screen reloaded = ReloadedCompat.createScreen(advancements);
        return reloaded != null ? reloaded : new AdvancementsScreen(advancements);
    }

    public static void recordEarned(ResourceLocation id) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player != null && minecraft.screen instanceof ClientAdvancements.Listener) {
            focus(minecraft.screen, minecraft.player.connection.getAdvancements(), id);
            clearPending();
            return;
        }

        if (!AdvancementConfig.get().focusLastEarnedOnOpen()) {
            clearPending();
            return;
        }

        pendingId = id;
        pendingFocus = true;
    }

    public static void applyPendingFocus(Screen screen) {
        if (!pendingFocus || !(screen instanceof ClientAdvancements.Listener)) {
            return;
        }

        ResourceLocation id = pendingId;
        clearPending();
        if (!AdvancementConfig.get().focusLastEarnedOnOpen() || id == null) {
            return;
        }

        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null || minecraft.player.connection == null) {
            return;
        }

        focus(screen, minecraft.player.connection.getAdvancements(), id);
    }

    public static void tick() {
        if (flashing == null) {
            return;
        }

        Minecraft minecraft = Minecraft.getInstance();
        if (!(minecraft.screen instanceof ClientAdvancements.Listener current) || current != listener) {
            resetFlash();
            return;
        }

        counter++;
        if (counter < 10) {
            return;
        }

        if (counter % 20 >= 10) {
            listener.onUpdateAdvancementProgress(flashing, NO_PROGRESS);
            return;
        }

        listener.onUpdateAdvancementProgress(flashing, DONE_PROGRESS);
        if (counter > AdvancementConfig.get().flashTicks()) {
            listener.onUpdateAdvancementProgress(flashing,
                    originalProgress == null ? NO_PROGRESS : originalProgress);
            resetFlash();
        }
    }

    private static void focus(Screen screen, ClientAdvancements advancements, ResourceLocation id) {
        AdvancementHolder holder = advancements.get(id);
        if (holder == null) {
            focusUnknown(advancements, id);
            return;
        }

        AdvancementNode node = advancements.getTree().get(holder.id());
        if (node == null) {
            focusUnknown(advancements, id);
            return;
        }

        AdvancementHolder tab = findTab(advancements, id, holder);
        advancements.setSelectedTab(tab, true);

        if (screen instanceof AdvancementsScreen vanilla) {
            scrollTo(vanilla, node);
        } else if (ReloadedCompat.handles(screen)) {
            ReloadedCompat.focus(screen, tab, node);
        }

        startFlash(advancements, holder, node);
    }

    /**
     * The client does not know the clicked advancement (for example another player's advancement
     * from a datapack this client lacks). Open the matching tab if one exists, but never scroll
     * to or select a node that is not there.
     */
    private static void focusUnknown(ClientAdvancements advancements, ResourceLocation id) {
        AdvancementHolder tab = findRootTab(advancements, id);
        if (tab == null) {
            SighmonkAdvancements.LOGGER.debug("Cannot open advancement {}: this client knows neither it nor its tab",
                    id);
            return;
        }

        advancements.setSelectedTab(tab, true);
        SighmonkAdvancements.LOGGER.debug("Advancement {} is unknown to this client; opened its tab without a selection",
                id);

        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player != null) {
            minecraft.player.displayClientMessage(
                    Component.translatableWithFallback("sighmonk_advancements.hidden_advancement",
                            "This advancement is not visible to you"), true);
        }
    }

    private static AdvancementHolder findTab(ClientAdvancements advancements, ResourceLocation id,
                                             AdvancementHolder advancement) {
        AdvancementHolder tab = findRootTab(advancements, id);
        if (tab != null) {
            return tab;
        }

        Advancement current = advancement.value();
        for (int i = 0; i < 20 && current.parent().isPresent(); i++) {
            AdvancementHolder parent = advancements.get(current.parent().get());
            if (parent == null) {
                break;
            }
            tab = parent;
            current = parent.value();
        }

        return tab == null ? advancement : tab;
    }

    /** The tab root is <namespace>:<first path segment>/root, falling back to <namespace>:root. */
    private static AdvancementHolder findRootTab(ClientAdvancements advancements, ResourceLocation id) {
        String path = id.getPath();
        String rootPath = (path.contains("/") ? path.substring(0, path.indexOf('/')) : path) + "/root";
        AdvancementHolder tab = advancements.get(ResourceLocation.fromNamespaceAndPath(id.getNamespace(), rootPath));
        if (tab != null) {
            return tab;
        }
        return advancements.get(ResourceLocation.fromNamespaceAndPath(id.getNamespace(), "root"));
    }

    private static void scrollTo(AdvancementsScreen screen, AdvancementNode node) {
        AdvancementTab tab = ((AdvancementsScreenAccessor) screen).sighmonk$getSelectedTab();
        if (tab == null) {
            return;
        }

        AdvancementWidget widget = screen.getAdvancementWidget(node);
        if (widget == null) {
            return;
        }

        AdvancementTabAccessor bounds = (AdvancementTabAccessor) tab;
        int midX = (bounds.sighmonk$getMaxX() - bounds.sighmonk$getMinX()) / 2;
        int midY = (bounds.sighmonk$getMaxY() - bounds.sighmonk$getMinY()) / 2;
        tab.scroll(midX - widget.getX(), midY - widget.getY());
    }

    private static void startFlash(ClientAdvancements advancements, AdvancementHolder holder, AdvancementNode node) {
        Minecraft minecraft = Minecraft.getInstance();
        if (!(minecraft.screen instanceof ClientAdvancements.Listener screenListener)) {
            return;
        }

        listener = screenListener;
        flashing = node;
        counter = 0;
        originalProgress = ((ClientAdvancementsAccessor) advancements).sighmonk$getProgress().get(holder);
    }

    private static void resetFlash() {
        listener = null;
        flashing = null;
        originalProgress = null;
        counter = 0;
    }

    private static void clearPending() {
        pendingId = null;
        pendingFocus = false;
    }
}
