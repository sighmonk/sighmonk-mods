package dev.sighmonk.tokens;

import net.minecraft.world.item.Item;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModItems {
    public static final DeferredRegister.Items ITEMS =
            DeferredRegister.createItems(SighmonkTokens.MOD_ID);

    /** The item id is a contract with the pack: quest rewards reference it by name. */
    public static final DeferredItem<SkillTokenItem> SKILL_TOKEN = ITEMS.registerItem(
            "skill_token", SkillTokenItem::new, new Item.Properties().stacksTo(64));

    public static void register(IEventBus modEventBus) {
        ITEMS.register(modEventBus);
    }

    private ModItems() {
    }
}
