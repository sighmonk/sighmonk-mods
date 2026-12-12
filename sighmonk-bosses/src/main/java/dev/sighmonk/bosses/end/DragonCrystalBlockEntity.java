package dev.sighmonk.bosses.end;

import java.util.Objects;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

public class DragonCrystalBlockEntity extends BlockEntity {
    private static final String BEAM_TARGET = "beam_target";

    /**
     * The block the crystal points its beam at, or {@code null} for the idle full-height column.
     * The ritual sets it on every anchor crystal, so the beam is drawn by the block instead of by
     * a spawned end crystal entity.
     */
    @Nullable
    private BlockPos beamTarget;

    public DragonCrystalBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.DRAGON_CRYSTAL.get(), pos, state);
    }

    @Nullable
    public BlockPos getBeamTarget() {
        return beamTarget;
    }

    public void setBeamTarget(@Nullable BlockPos target) {
        if (Objects.equals(beamTarget, target)) {
            return;
        }
        beamTarget = target;
        setChanged();
        if (level != null && !level.isClientSide) {
            BlockState state = getBlockState();
            level.sendBlockUpdated(worldPosition, state, state, Block.UPDATE_CLIENTS);
        }
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        beamTarget = tag.contains(BEAM_TARGET) ? BlockPos.of(tag.getLong(BEAM_TARGET)) : null;
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        writeBeamTarget(tag);
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return writeBeamTarget(new CompoundTag());
    }

    @Override
    public ClientboundBlockEntityDataPacket getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    private CompoundTag writeBeamTarget(CompoundTag tag) {
        if (beamTarget != null) {
            tag.putLong(BEAM_TARGET, beamTarget.asLong());
        }
        return tag;
    }
}
