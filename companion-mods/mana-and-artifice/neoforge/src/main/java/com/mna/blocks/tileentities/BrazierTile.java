package com.mna.blocks.tileentities;


import net.minecraft.core.HolderLookup;
import com.mna.blocks.tileentities.init.TileEntityInit;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import com.mna.port.Nbt;

public class BrazierTile extends BlockEntity {
    private int color = -1;

    public BrazierTile(BlockPos pPos, BlockState pBlockState) {
        super(TileEntityInit.BRAZIER.get(), pPos, pBlockState);
    }

    public int getColor() {
        return this.color;
    }

    public void setColor(int color) {
        this.color = color;
        if (!this.getLevel().isClientSide()) {
            this.getLevel().sendBlockUpdated(this.getBlockPos(), this.getBlockState(), this.getBlockState(), 3);
        }
    }

    public void saveAdditional(CompoundTag nbt, HolderLookup.Provider pRegistries) {
        nbt.putInt("color", this.color);
    }

    protected void loadAdditional(CompoundTag nbt, HolderLookup.Provider pRegistries) {
        if (nbt.contains("color")) {
            this.color = nbt.getInt("color");
        }

        super.loadAdditional(nbt, pRegistries);
    }

    public ClientboundBlockEntityDataPacket getUpdatePacket() {
        CompoundTag nbt = new CompoundTag();
        nbt.putInt("color", this.color);
        return ClientboundBlockEntityDataPacket.create(this);
    }

    public CompoundTag getUpdateTag(HolderLookup.Provider pRegistries) {
        CompoundTag superTag = super.getUpdateTag(pRegistries);
        superTag.putInt("color", this.color);
        return superTag;
    }

    public void handleUpdateTag(CompoundTag tag, HolderLookup.Provider registries) {
        super.handleUpdateTag(tag, registries);
        this.color = tag.getInt("color");
    }

    public void onDataPacket(Connection net, ClientboundBlockEntityDataPacket pkt, HolderLookup.Provider registries) {
        this.color = pkt.getTag().getInt("color");
    }
}
