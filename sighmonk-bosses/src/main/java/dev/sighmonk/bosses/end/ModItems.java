package dev.sighmonk.bosses.end;

import dev.sighmonk.bosses.SighmonkBosses;

import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModItems {
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(SighmonkBosses.MOD_ID);

    /**
     * A Dragon Crystal closes the ritual chain, so it is EPIC in {@code docs/item-tiers.md},
     * together with the signature grimoires the only EPIC items.
     */
    private static final Rarity DRAGON_CRYSTAL_RARITY = Rarity.EPIC;

    public static final DeferredItem<DragonCrystalItem> RED = register(DragonCrystalColor.RED, ModBlocks.RED);
    public static final DeferredItem<DragonCrystalItem> GREEN = register(DragonCrystalColor.GREEN, ModBlocks.GREEN);
    public static final DeferredItem<DragonCrystalItem> BLUE = register(DragonCrystalColor.BLUE, ModBlocks.BLUE);
    public static final DeferredItem<DragonCrystalItem> PURPLE = register(DragonCrystalColor.PURPLE, ModBlocks.PURPLE);

    private static DeferredItem<DragonCrystalItem> register(DragonCrystalColor color,
            DeferredBlock<DragonCrystalBlock> block) {
        return ITEMS.register(color.itemId(), () -> new DragonCrystalItem(block.get(), color,
                new Item.Properties().fireResistant().rarity(DRAGON_CRYSTAL_RARITY)));
    }

    public static DeferredItem<DragonCrystalItem> get(DragonCrystalColor color) {
        return switch (color) {
            case RED -> RED;
            case GREEN -> GREEN;
            case BLUE -> BLUE;
            case PURPLE -> PURPLE;
        };
    }

    public static void register(IEventBus modEventBus) {
        ITEMS.register(modEventBus);
    }

    private ModItems() {
    }
}
