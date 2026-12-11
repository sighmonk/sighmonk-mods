package dev.sighmonk.tokens;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.inventory.MenuType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.extensions.IMenuTypeExtension;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModMenus {
    public static final DeferredRegister<MenuType<?>> MENUS =
            DeferredRegister.create(Registries.MENU, SighmonkTokens.MOD_ID);

    public static final DeferredHolder<MenuType<?>, MenuType<TokenMenu>> SKILL_TOKEN =
            MENUS.register("skill_token", () -> IMenuTypeExtension.create(TokenMenu::createClient));

    public static void register(IEventBus modEventBus) {
        MENUS.register(modEventBus);
    }

    private ModMenus() {
    }
}
