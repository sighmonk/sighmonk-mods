package dev.sighmonk.bosses.end;

import dev.sighmonk.bosses.SighmonkBosses;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModBlockEntities {
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, SighmonkBosses.MOD_ID);

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<DragonCrystalBlockEntity>> DRAGON_CRYSTAL =
            BLOCK_ENTITIES.register("dragon_crystal", () -> BlockEntityType.Builder.of(
                    DragonCrystalBlockEntity::new,
                    ModBlocks.RED.get(),
                    ModBlocks.GREEN.get(),
                    ModBlocks.BLUE.get(),
                    ModBlocks.PURPLE.get()).build(null));

    public static void register(IEventBus modEventBus) {
        BLOCK_ENTITIES.register(modEventBus);
    }

    private ModBlockEntities() {
    }
}
