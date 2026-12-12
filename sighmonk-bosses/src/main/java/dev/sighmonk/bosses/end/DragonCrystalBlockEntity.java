package dev.sighmonk.bosses.end;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

public class DragonCrystalBlockEntity extends BlockEntity {
    public DragonCrystalBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.DRAGON_CRYSTAL.get(), pos, state);
    }
}
