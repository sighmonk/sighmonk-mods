package dev.sighmonk.advancements.client;

import dev.sighmonk.advancements.SighmonkAdvancements;
import java.lang.reflect.Constructor;
import java.lang.reflect.Method;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.advancements.AdvancementNode;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.multiplayer.ClientAdvancements;

/**
 * Advancements Reloaded replaces the vanilla screen with its own {@code Screen} subclass that has
 * its own tabs and widgets (it is not an {@code AdvancementsScreen}). Its screen implements
 * {@code ClientAdvancements.Listener} and exposes the pieces we need publicly, so this adapter
 * uses reflection: no compile-time dependency, and a renamed class or constructor only means the
 * vanilla screen without focus instead of a crash.
 */
final class ReloadedCompat {
    private static final String SCREEN_CLASS = "codes.atomys.advr.screens.AdvancementReloadedScreen";

    private static Class<?> screenClass;
    private static Constructor<?> constructor;
    private static Method selectTab;
    private static Method getWidget;
    private static Method setWidget;
    private static boolean resolved;

    private ReloadedCompat() {
    }

    static boolean handles(Screen screen) {
        return resolve() && screenClass.isInstance(screen);
    }

    /**
     * Builds the Reloaded screen the way its own keybind replacement does, so a chat click opens
     * the same screen the game opens normally. Returns {@code null} when the mod is absent or its
     * constructor changed; the caller then falls back to the vanilla screen.
     */
    static Screen createScreen(ClientAdvancements advancements) {
        if (!resolve() || constructor == null) {
            return null;
        }

        try {
            if (constructor.getParameterCount() == 2) {
                return (Screen) constructor.newInstance(advancements, null);
            }
            return (Screen) constructor.newInstance(advancements);
        } catch (ReflectiveOperationException | RuntimeException exception) {
            SighmonkAdvancements.LOGGER.debug("Could not open Advancements Reloaded, using the vanilla screen",
                    exception);
            return null;
        }
    }

    static void focus(Screen screen, AdvancementHolder tabRoot, AdvancementNode node) {
        if (selectTab == null || getWidget == null || setWidget == null) {
            return;
        }

        try {
            selectTab.invoke(screen, tabRoot);
            Object widget = getWidget.invoke(screen, node);
            if (widget != null) {
                setWidget.invoke(screen, widget);
            }
        } catch (ReflectiveOperationException | RuntimeException exception) {
            selectTab = null;
            getWidget = null;
            setWidget = null;
            SighmonkAdvancements.LOGGER.debug("Could not focus {} in Advancements Reloaded",
                    node.holder().id(), exception);
        }
    }

    private static boolean resolve() {
        if (resolved) {
            return screenClass != null;
        }
        resolved = true;

        try {
            screenClass = Class.forName(SCREEN_CLASS);
        } catch (ClassNotFoundException exception) {
            SighmonkAdvancements.LOGGER.debug("Advancements Reloaded is not installed");
            return false;
        }

        resolveConstructor();
        resolveFocusMethods();
        return true;
    }

    private static void resolveConstructor() {
        try {
            constructor = screenClass.getConstructor(ClientAdvancements.class);
        } catch (NoSuchMethodException ignored) {
            try {
                constructor = screenClass.getConstructor(ClientAdvancements.class, Screen.class);
            } catch (NoSuchMethodException exception) {
                constructor = null;
                SighmonkAdvancements.LOGGER.warn("Advancements Reloaded constructors changed, "
                        + "the advancements screen will open as vanilla", exception);
            }
        }
    }

    private static void resolveFocusMethods() {
        try {
            selectTab = screenClass.getMethod("onSelectedTabChanged", AdvancementHolder.class);
            getWidget = screenClass.getMethod("getAdvancementWidget", AdvancementNode.class);
            setWidget = screenClass.getMethod("setSelectedWidget", getWidget.getReturnType());
        } catch (NoSuchMethodException exception) {
            selectTab = null;
            getWidget = null;
            setWidget = null;
            SighmonkAdvancements.LOGGER.warn("Advancements Reloaded API changed, "
                    + "the advancements screen will open without focus", exception);
        }
    }
}
