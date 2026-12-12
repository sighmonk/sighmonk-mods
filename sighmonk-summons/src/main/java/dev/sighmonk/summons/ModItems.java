package dev.sighmonk.summons;

import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModItems {
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(SighmonkSummons.MOD_ID);

    /**
     * The Summoner's class item, earned with the class rather than picked up: RARE in
     * {@code docs/item-tiers.md}.
     */
    private static final Rarity BRACELET_RARITY = Rarity.RARE;

    public static final DeferredItem<Item> CONTROL_BRACELET = ITEMS.register("control_bracelet",
            () -> new ControlBraceletItem(new Item.Properties().stacksTo(1).rarity(BRACELET_RARITY)));

    public static void register(IEventBus modEventBus) {
        ITEMS.register(modEventBus);
    }

    private ModItems() {
    }
}
