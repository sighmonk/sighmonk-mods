package dev.sighmonk.advancements.client;

import dev.sighmonk.advancements.SighmonkAdvancements;
import java.lang.reflect.Method;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.advancements.AdvancementNode;
import net.minecraft.client.gui.screens.Screen;

/**
 * Advancements Reloaded replaces the vanilla screen with its own {@code Screen} subclass that has
 * its own tabs and widgets (it is not an {@code AdvancementsScreen}). Its screen implements
 * {@code ClientAdvancements.Listener} and exposes the pieces we need publicly, so this adapter
 * uses reflection: no compile-time dependency, and a renamed class only means "no focus" instead
 * of a crash.
 */
final class ReloadedCompat {
    private static final String SCREEN_CLASS = "codes.atomys.advr.screens.AdvancementReloadedScreen";

    private static Method selectTab;
    private static Method getWidget;
    private static Method setWidget;
    private static boolean resolved;

    private ReloadedCompat() {
    }

    static boolean handles(Screen screen) {
        return screen.getClass().getName().equals(SCREEN_CLASS);
    }

    static void focus(Screen screen, AdvancementHolder tabRoot, AdvancementNode node) {
        if (!resolve(screen.getClass())) {
            return;
        }

        try {
            selectTab.invoke(screen, tabRoot);
            Object widget = getWidget.invoke(screen, node);
            if (widget != null) {
                setWidget.invoke(screen, widget);
            }
        } catch (ReflectiveOperationException | RuntimeException exception) {
            resolved = false;
            selectTab = null;
            getWidget = null;
            setWidget = null;
            SighmonkAdvancements.LOGGER.debug("Could not focus {} in Advancements Reloaded",
                    node.holder().id(), exception);
        }
    }

    private static boolean resolve(Class<?> screenClass) {
        if (resolved) {
            return selectTab != null;
        }
        resolved = true;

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
        return selectTab != null;
    }
}
