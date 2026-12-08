package dev.sighmonk.end;

import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModItems {
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(SighmonkEnd.MOD_ID);

    public static final DeferredItem<BlockItem> RED = register(DragonCrystalColor.RED, ModBlocks.RED);
    public static final DeferredItem<BlockItem> GREEN = register(DragonCrystalColor.GREEN, ModBlocks.GREEN);
    public static final DeferredItem<BlockItem> BLUE = register(DragonCrystalColor.BLUE, ModBlocks.BLUE);
    public static final DeferredItem<BlockItem> PURPLE = register(DragonCrystalColor.PURPLE, ModBlocks.PURPLE);

    private static DeferredItem<BlockItem> register(DragonCrystalColor color, DeferredBlock<DragonCrystalBlock> block) {
        return ITEMS.register(color.itemId(), () -> new BlockItem(block.get(), new Item.Properties()));
    }

    public static void register(IEventBus modEventBus) {
        ITEMS.register(modEventBus);
    }

    private ModItems() {
    }
}
