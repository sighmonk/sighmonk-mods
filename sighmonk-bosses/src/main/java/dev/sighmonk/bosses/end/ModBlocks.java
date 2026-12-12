package dev.sighmonk.bosses.end;

import dev.sighmonk.bosses.SighmonkBosses;

import java.util.List;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModBlocks {
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(SighmonkBosses.MOD_ID);

    public static final DeferredBlock<DragonCrystalBlock> RED = register(DragonCrystalColor.RED);
    public static final DeferredBlock<DragonCrystalBlock> GREEN = register(DragonCrystalColor.GREEN);
    public static final DeferredBlock<DragonCrystalBlock> BLUE = register(DragonCrystalColor.BLUE);
    public static final DeferredBlock<DragonCrystalBlock> PURPLE = register(DragonCrystalColor.PURPLE);

    private static DeferredBlock<DragonCrystalBlock> register(DragonCrystalColor color) {
        return BLOCKS.register(color.itemId(), () -> new DragonCrystalBlock(color,
                BlockBehaviour.Properties.of()
                        .mapColor(MapColor.COLOR_PURPLE)
                        .noCollission()
                        .noOcclusion()
                        .lightLevel(state -> 15)
                        .strength(0.3F, 1200.0F)
                        .sound(SoundType.GLASS)));
    }

    public static DeferredBlock<DragonCrystalBlock> get(DragonCrystalColor color) {
        return switch (color) {
            case RED -> RED;
            case GREEN -> GREEN;
            case BLUE -> BLUE;
            case PURPLE -> PURPLE;
        };
    }

    public static List<DeferredBlock<DragonCrystalBlock>> all() {
        return List.of(RED, GREEN, BLUE, PURPLE);
    }

    public static void register(IEventBus modEventBus) {
        BLOCKS.register(modEventBus);
    }

    private ModBlocks() {
    }
}
