package com.mna.blocks.tileentities;


import net.minecraft.core.HolderLookup;
import com.mna.api.blocks.tile.TileEntityWithInventory;
import com.mna.api.tools.MATags;
import com.mna.blocks.ritual.ChalkRuneBlock;
import com.mna.blocks.tileentities.init.TileEntityInit;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.common.extensions.IBlockEntityExtension;
import com.mna.port.Nbt;

public class ChalkRuneTile extends TileEntityWithInventory implements IBlockEntityExtension {
    private static final int MAX_ITEMS = 1;
    public static final int INVENTORY_SLOT_INDEX = 0;
    private boolean readOnly = false;
    private boolean ghostItem = false;

    public ChalkRuneTile(BlockEntityType<?> tileEntityTypeIn, BlockPos pos, BlockState state) {
        super(tileEntityTypeIn, pos, state, 1);
    }

    public ChalkRuneTile(BlockPos pos, BlockState state) {
        this(TileEntityInit.CHALK_RUNE.get(), pos, state);
    }

    @Override
    public void setItem(int index, ItemStack stack) {
        if (!this.readOnly && !this.ghostItem) {
            super.setItem(index, stack);
            this.getLevel().sendBlockUpdated(this.getBlockPos(), this.getBlockState(), this.getBlockState(), 3);
        }
    }

    @Override
    public ItemStack removeItemNoUpdate(int index) {
        if (!this.readOnly && !this.ghostItem) {
            ItemStack stack = super.removeItemNoUpdate(index);
            this.getLevel().sendBlockUpdated(this.getBlockPos(), this.getBlockState(), this.getBlockState(), 3);
            return stack;
        } else {
            return ItemStack.EMPTY;
        }
    }

    @Override
    public ItemStack removeItem(int index, int count) {
        ItemStack out = super.removeItem(index, count);
        this.getLevel().sendBlockUpdated(this.getBlockPos(), this.getBlockState(), this.getBlockState(), 3);
        return out;
    }

    public void clearStack() {
        super.removeItemNoUpdate(0);
    }

    public void setReadOnly(boolean readOnly) {
        this.readOnly = readOnly;
    }

    public void setGhostItem(boolean ghost) {
        this.ghostItem = ghost;
    }

    public boolean isGhostItem() {
        return this.ghostItem;
    }

    @Override
    public int getContainerSize() {
        return 1;
    }

    public CompoundTag getUpdateTag(HolderLookup.Provider pRegistries) {
        CompoundTag base = super.getUpdateTag(pRegistries);
        CompoundTag sub = new CompoundTag();
        com.mna.port.ItemHelper.save(this.getItem(0), sub);
        base.put("invSync", sub);
        return base;
    }

    
    public void handleUpdateTag(net.minecraft.core.HolderLookup.Provider registries, CompoundTag tag) {
        super.handleUpdateTag(tag, registries);
        CompoundTag sub = tag.getCompound("invSync");
        this.setItem(0, ItemStack.parseOptional(registries, sub));
    }

    public ClientboundBlockEntityDataPacket getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    
    public void onDataPacket(Connection net, ClientboundBlockEntityDataPacket pkt, HolderLookup.Provider registries) {
        CompoundTag sub = pkt.getTag().getCompound("invSync");
        this.setItem(0, ItemStack.parseOptional(registries, sub));
    }

    public int getMaxStackSize() {
        return 1;
    }

    public ItemStack getDisplayedItem() {
        return this.getItem(0);
    }

    public boolean MatchesReagent(ResourceLocation rLoc) {
        return this.getItem(0).isEmpty() ? false : MATags.isItemEqual(this.getItem(0), rLoc);
    }

    @Override
    protected void loadAdditional(CompoundTag compound, HolderLookup.Provider pRegistries) {
        super.loadAdditional(compound, pRegistries);
        if (compound.contains("readOnly")) {
            this.readOnly = compound.getBoolean("readOnly");
        }

        if (compound.contains("ghostItem")) {
            this.ghostItem = compound.getBoolean("ghostItem");
        }
    }

    @Override
    public void saveAdditional(CompoundTag compound, HolderLookup.Provider pRegistries) {
        super.saveAdditional(compound, pRegistries);
        compound.putBoolean("readOnly", this.readOnly);
        compound.putBoolean("ghostItem", this.ghostItem);
    }

    @Override
    public int[] getSlotsForFace(Direction side) {
        return new int[]{0};
    }

    @Override
    public boolean canPlaceItemThroughFace(int index, ItemStack itemStackIn, Direction direction) {
        return !this.isGhostItem() && !this.getBlockState().getValue(ChalkRuneBlock.ACTIVATED) ? this.getItem(0).isEmpty() : false;
    }

    @Override
    public boolean canTakeItemThroughFace(int index, ItemStack stack, Direction direction) {
        return !this.isGhostItem() && !this.getBlockState().getValue(ChalkRuneBlock.ACTIVATED) ? !this.getItem(0).isEmpty() : false;
    }
}
