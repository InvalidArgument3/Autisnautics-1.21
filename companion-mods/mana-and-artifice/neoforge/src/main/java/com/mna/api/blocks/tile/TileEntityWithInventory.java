package com.mna.api.blocks.tile;


import net.minecraft.core.HolderLookup;
import java.util.HashMap;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.Container;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.wrapper.SidedInvWrapper;
import com.mna.port.InvHelper;

public class TileEntityWithInventory extends BlockEntity implements Container, WorldlyContainer {
    protected NonNullList<ItemStack> inventoryItems;
    protected boolean ignoreQtyLimit = false;
    protected HashMap<Direction, IItemHandler> sidedHandlers;

    public TileEntityWithInventory(BlockEntityType<?> tileEntityTypeIn, BlockPos pos, BlockState state, int inventorySize) {
        super(tileEntityTypeIn, pos, state);
        this.inventoryItems = NonNullList.withSize(inventorySize, ItemStack.EMPTY);
        this.sidedHandlers = new HashMap<>();
    }

    protected IItemHandler getOrCreateSidedHandler(Direction side) {
        return this.sidedHandlers.computeIfAbsent(side, s -> new SidedInvWrapper(this, s));
    }

    /** 1.21.1 exposes block-entity inventories through the level with a side; see CapabilitiesInit. */
    @Nullable
    public IItemHandler getItemHandler(@Nullable Direction side) {
        return this.remove ? null : this.getOrCreateSidedHandler(side);
    }

    public void clearContent() {
        this.setChanged();
        this.inventoryItems.clear();
    }

    public int getContainerSize() {
        return this.inventoryItems.size();
    }

    public boolean isEmpty() {
        for (ItemStack itemstack : this.inventoryItems) {
            if (!itemstack.isEmpty()) {
                return false;
            }
        }

        return true;
    }

    public boolean hasStack(int index) {
        return !this.getItem(index).isEmpty();
    }

    public ItemStack getItem(int index) {
        return this.inventoryItems.get(index);
    }

    public ItemStack removeItem(int index, int count) {
        ItemStack output = ContainerHelper.removeItem(this.inventoryItems, index, count);
        this.setChanged();
        return output;
    }

    public ItemStack removeItemNoUpdate(int index) {
        ItemStack itemstack = this.inventoryItems.get(index);
        if (itemstack.isEmpty()) {
            return ItemStack.EMPTY;
        }

        this.inventoryItems.set(index, ItemStack.EMPTY);
        this.setChanged();
        return itemstack;
    }

    public void setItem(int index, ItemStack stack) {
        this.inventoryItems.set(index, stack);
        if (!this.ignoreQtyLimit && !stack.isEmpty() && stack.getCount() > this.getMaxStackSize()) {
            stack.setCount(this.getMaxStackSize());
        }

        this.setChanged();
    }

    public boolean canPlaceItemThroughFace(int index, ItemStack itemStackIn, Direction direction) {
        return false;
    }

    public int[] getSlotsForFace(Direction side) {
        return new int[0];
    }

    public boolean canTakeItemThroughFace(int index, ItemStack stack, Direction direction) {
        return false;
    }

    public boolean stillValid(Player player) {
        return this.level.getBlockEntity(this.worldPosition) != this ? false : this.getBlockPos().closerToCenterThan(player.position(), 8.0);
    }

    public void saveAdditional(CompoundTag compound, HolderLookup.Provider pRegistries) {
        InvHelper.saveAllItems(compound, this.inventoryItems);
    }

    protected void loadAdditional(CompoundTag compound, HolderLookup.Provider pRegistries) {
        super.loadAdditional(compound, pRegistries);
        InvHelper.loadAllItems(compound, this.inventoryItems);
    }
}
