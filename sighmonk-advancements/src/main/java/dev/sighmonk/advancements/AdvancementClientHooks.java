package dev.sighmonk.advancements;

import java.util.function.Consumer;
import net.minecraft.resources.ResourceLocation;

/** Keeps the common payload class free of client-only references. */
public final class AdvancementClientHooks {
    private static Consumer<ResourceLocation> earnedHandler = id -> {
    };

    public static void setEarnedHandler(Consumer<ResourceLocation> handler) {
        earnedHandler = handler;
    }

    public static void handleEarned(ResourceLocation id) {
        earnedHandler.accept(id);
    }

    private AdvancementClientHooks() {
    }
}
