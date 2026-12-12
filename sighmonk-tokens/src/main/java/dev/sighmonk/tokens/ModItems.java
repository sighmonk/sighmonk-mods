package dev.sighmonk.tokens;

import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModItems {
    public static final DeferredRegister.Items ITEMS =
            DeferredRegister.createItems(SighmonkTokens.MOD_ID);

    /**
     * Tokens are quest currency, not filler: RARE in {@code docs/item-tiers.md}. The colour is the
     * only signal a token gets, so it must not fall back to the white of a common item.
     */
    private static final Rarity TOKEN_RARITY = Rarity.RARE;

    /** The item ids are a contract with the pack: quest rewards reference them by name. */
    public static final DeferredItem<TokenItem> SKILL_TOKEN = ITEMS.registerItem(
            "skill_token", TokenItem::new, new Item.Properties().stacksTo(64).rarity(TOKEN_RARITY));

    /** Spends only into the categories listed under {@code dragon_token_listed}. */
    public static final DeferredItem<TokenItem> DRAGON_TOKEN = ITEMS.registerItem(
            "dragon_token", TokenItem::new, new Item.Properties().stacksTo(64).rarity(TOKEN_RARITY));

    public static void register(IEventBus modEventBus) {
        ITEMS.register(modEventBus);
    }

    private ModItems() {
    }
}
