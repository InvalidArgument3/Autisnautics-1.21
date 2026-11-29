package com.mna.gui.containers.block;

import com.mna.api.gui.SingleItemSlot;
import com.mna.blocks.tileentities.SeerStoneTile;
import com.mna.gui.containers.ContainerInit;
import com.mna.gui.containers.slots.ItemFilterSlot;
import com.mna.items.ItemInit;
import com.mna.items.filters.SeerStoneItems;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.wrapper.InvWrapper;

public class ContainerSeerStone extends AbstractContainerMenu {
    private final SeerStoneTile seer;
    public static int SIZE = 36;

    public ContainerSeerStone(int i, Inventory playerInventory, FriendlyByteBuf packetBuffer) {
        this(i, playerInventory, (SeerStoneTile)playerInventory.player.level().getBlockEntity(packetBuffer.readBlockPos()));
    }

    public ContainerSeerStone(int id, Inventory playerInventory, SeerStoneTile seerStoneTile) {
        super(ContainerInit.SEER_STONE.get(), id);
        this.seer = seerStoneTile;
        InvWrapper wrapper = new InvWrapper(this.seer);
        int slotIndex = 0;

        for (int col = 0; col < 9; col++) {
            for (int row = 0; row < 2; row++) {
                this.addSlot(new ItemFilterSlot(wrapper, slotIndex++, 37 + col * 18, 19 + row * 18, new SeerStoneItems()));
            }
        }

        for (int col = 0; col < 9; col++) {
            for (int row = 0; row < 2; row++) {
                this.addSlot(new ItemFilterSlot(wrapper, slotIndex++, 37 + col * 18, 57 + row * 18, new SeerStoneItems()));
            }
        }

        this.addSlot(new SingleItemSlot(wrapper, slotIndex++, 100, 95, ItemInit.RUNE_MARKING.get()));
        this.addSlot(new SingleItemSlot(wrapper, slotIndex++, 118, 95, ItemInit.RUNE_MARKING.get()));

        for (int xpos = 0; xpos < 3; xpos++) {
            for (int ypos = 0; ypos < 9; ypos++) {
                this.addSlot(new Slot(playerInventory, ypos + xpos * 9 + 9, 37 + ypos * 18, 127 + xpos * 18));
            }
        }

        for (int xpos = 0; xpos < 9; xpos++) {
            this.addSlot(new Slot(playerInventory, xpos, 37 + xpos * 18, 185));
        }
    }

    public boolean stillValid(Player playerIn) {
        return this.seer.stillValid(playerIn);
    }

    public ItemStack quickMoveStack(Player playerIn, int index) {
        ItemStack itemstack = ItemStack.EMPTY;
        Slot slot = (Slot)this.slots.get(index);
        if (slot != null && slot.hasItem()) {
            ItemStack itemstack1 = slot.getItem();
            itemstack = itemstack1.copy();
            if (index < SIZE) {
                if (!this.moveItemStackTo(itemstack1, SIZE, this.slots.size(), true)) {
                    return ItemStack.EMPTY;
                }
            } else if (!this.moveItemStackTo(itemstack1, 0, SIZE, false)) {
                return ItemStack.EMPTY;
            }

            if (itemstack1.isEmpty()) {
                slot.set(ItemStack.EMPTY);
            } else {
                slot.setChanged();
            }
        }

        return itemstack;
    }

    public void removed(Player playerIn) {
        super.removed(playerIn);
        if (!this.seer.getLevel().isClientSide()) {
            this.seer.buildFilters();
            this.seer.getLevel().sendBlockUpdated(this.seer.getBlockPos(), this.seer.getBlockState(), this.seer.getBlockState(), 3);
        }
    }
}
