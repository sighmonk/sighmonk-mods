package dev.sighmonk.advancements;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * The custom stat Heracles reads for the advancement hunter quests.
 *
 * <p>The pack used to register this from a KubeJS startup script, and publishing it from a
 * server script failed with a {@code NullPointerException} inside {@code Stat}'s constructor,
 * because the Rhino bridge handed {@code Stats.CUSTOM.get} a value that was not in
 * {@code BuiltInRegistries.CUSTOM_STAT}. Registering the id in compiled code removes that
 * bridge: the registry entry exists before any stat is built, so {@code Stats.CUSTOM.get}
 * always returns a usable {@code Stat}.
 */
public final class ModStats {
    public static final DeferredRegister<ResourceLocation> CUSTOM_STATS =
            DeferredRegister.create(Registries.CUSTOM_STAT, SighmonkAdvancements.MOD_ID);

    /** Total displayed advancements earned by the player; read by the {@code heracles:stat} tasks. */
    public static final DeferredHolder<ResourceLocation, ResourceLocation> ADVANCEMENTS =
            CUSTOM_STATS.register("advancements",
                    () -> ResourceLocation.fromNamespaceAndPath(SighmonkAdvancements.MOD_ID, "advancements"));

    /**
     * Advancements earned since the last claim of the repeatable quest, capped at one block of 25.
     * The repeatable hunter quest reads this one, so its card always shows {@code n / 25}.
     */
    public static final DeferredHolder<ResourceLocation, ResourceLocation> CYCLE =
            CUSTOM_STATS.register("advancement_cycle",
                    () -> ResourceLocation.fromNamespaceAndPath(SighmonkAdvancements.MOD_ID, "advancement_cycle"));

    private ModStats() {
    }

    public static void register(IEventBus modEventBus) {
        CUSTOM_STATS.register(modEventBus);
    }
}
