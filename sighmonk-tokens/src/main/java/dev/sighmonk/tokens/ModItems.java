package dev.sighmonk.tokens;

import net.minecraft.world.item.Item;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModItems {
    public static final DeferredRegister.Items ITEMS =
            DeferredRegister.createItems(SighmonkTokens.MOD_ID);

    /** The item ids are a contract with the pack: quest rewards reference them by name. */
    public static final DeferredItem<TokenItem> SKILL_TOKEN = ITEMS.registerItem(
            "skill_token", TokenItem::new, new Item.Properties().stacksTo(64));

    /** Spends only into the categories listed under {@code dragon_token_listed}. */
    public static final DeferredItem<TokenItem> DRAGON_TOKEN = ITEMS.registerItem(
            "dragon_token", TokenItem::new, new Item.Properties().stacksTo(64));

    public static void register(IEventBus modEventBus) {
        ITEMS.register(modEventBus);
    }

    private ModItems() {
    }
}
