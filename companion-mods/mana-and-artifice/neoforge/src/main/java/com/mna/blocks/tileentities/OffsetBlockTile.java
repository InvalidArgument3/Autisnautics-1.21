package com.mna.blocks.tileentities;


import net.minecraft.core.HolderLookup;
import com.mna.api.blocks.tile.IOffsetTile;
import com.mna.blocks.tileentities.init.TileEntityInit;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import com.mna.port.Nbt;

public class OffsetBlockTile extends BlockEntity implements IOffsetTile {
    private BlockPos offset = new BlockPos(0, 0, 0);

    public OffsetBlockTile(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    public OffsetBlockTile(BlockPos pos, BlockState state) {
        this(TileEntityInit.FILLER_TILE.get(), pos, state);
    }

    @Override
    public BlockPos getOffset() {
        return this.offset;
    }

    @Override
    public void setOffset(BlockPos offset) {
        this.offset = offset;
        if (!this.getLevel().isClientSide()) {
            this.getLevel().sendBlockUpdated(this.getBlockPos(), this.getBlockState(), this.getBlockState(), 3);
        }
    }

    public void saveAdditional(CompoundTag nbt, HolderLookup.Provider pRegistries) {
        nbt.put("offset", NbtUtils.writeBlockPos(this.offset));
    }

    protected void loadAdditional(CompoundTag nbt, HolderLookup.Provider pRegistries) {
        this.offset = NbtUtils.readBlockPos(nbt, "offset").orElse(net.minecraft.core.BlockPos.ZERO);
        super.loadAdditional(nbt, pRegistries);
    }

    public ClientboundBlockEntityDataPacket getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    public void onDataPacket(Connection net, ClientboundBlockEntityDataPacket pkt, HolderLookup.Provider registries) {
        super.onDataPacket(net, pkt, registries);
        NbtUtils.readBlockPos(pkt.getTag(), "offset").ifPresent(pos -> this.offset = pos);
    }

    public CompoundTag getUpdateTag(HolderLookup.Provider pRegistries) {
        CompoundTag tag = super.getUpdateTag(pRegistries);
        tag.put("offset", NbtUtils.writeBlockPos(this.offset));
        return tag;
    }

    public void handleUpdateTag(CompoundTag tag, HolderLookup.Provider registries) {
        super.handleUpdateTag(tag, registries);
        this.offset = NbtUtils.readBlockPos(tag, "offset").orElse(net.minecraft.core.BlockPos.ZERO);
    }
}
