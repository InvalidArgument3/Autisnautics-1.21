package com.mna.api.gui;

import com.mna.api.ManaAndArtificeMod;
import com.mna.api.affinity.Affinity;
import com.mna.api.blocks.tile.EldrinCapacitorTile;
import com.mna.api.faction.IFaction;
import javax.annotation.Nullable;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.DataSlot;
import net.minecraft.world.item.ItemStack;

public class EldrinCapacitorPermissionsContainer extends AbstractContainerMenu {
    private static final int MAX_INTERACT_DISTANCE = 256;
    private Player user;
    private EldrinCapacitorTile tile;

    public EldrinCapacitorPermissionsContainer(int i, Inventory playerInventory, FriendlyByteBuf packetBuffer) {
        this(i, playerInventory, ((EldrinCapacitorTile)playerInventory.player.level().getBlockEntity(packetBuffer.readBlockPos())).readFrom(packetBuffer));
    }

    public EldrinCapacitorPermissionsContainer(int i, Inventory playerInv, EldrinCapacitorTile tile) {
        super(ManaAndArtificeMod.getContainerHelper().GetEldrinPermissionsContainerType(), i);
        this.user = playerInv.player;
        this.tile = tile;
        this.addDataSlots(tile);
        tile.addContainer(this);
    }

    public void removed(Player pPlayer) {
        super.removed(pPlayer);
        this.tile.removeContainer(this);
    }

    public ItemStack quickMoveStack(Player pPlayer, int pIndex) {
        return ItemStack.EMPTY;
    }

    public boolean stillValid(Player pPlayer) {
        return this.user != null && this.tile != null && this.user == pPlayer
            ? this.tile.getBlockPos().distToCenterSqr(pPlayer.getX(), pPlayer.getY(), pPlayer.getZ()) <= 256.0
            : false;
    }

    public boolean clickMenuButton(Player pPlayer, int pId) {
        switch (pId) {
            case 0:
                this.toggleShareTeam();
                break;
            case 1:
                this.toggleShareFaction();
                break;
            case 2:
                this.toggleSharePublic();
                break;
            default:
                return false;
        }

        return true;
    }

    public void setData(int pId, int pData) {
        super.setData(pId, pData);
        this.broadcastChanges();
    }

    public boolean userCanEdit() {
        return this.user.getGameProfile().getId().equals(this.tile.getPlacedBy());
    }

    public boolean shareTeam() {
        return ((DataSlot)this.dataSlots.get(0)).get() == 1;
    }

    public boolean shareFaction() {
        return ((DataSlot)this.dataSlots.get(1)).get() == 1;
    }

    public boolean sharePublic() {
        return ((DataSlot)this.dataSlots.get(2)).get() == 1;
    }

    public float getAmount(Affinity affinity) {
        int dataSlotIndex = -1;
        byte var3;
        switch (affinity.getShiftAffinity()) {
            case ARCANE:
                var3 = 3;
                break;
            case EARTH:
                var3 = 7;
                break;
            case ENDER:
                var3 = 4;
                break;
            case FIRE:
                var3 = 5;
                break;
            case WATER:
                var3 = 6;
                break;
            case WIND:
                var3 = 8;
                break;
            default:
                return 0.0F;
        }

        return ((DataSlot)this.dataSlots.get(var3)).get() / 100.0F;
    }

    public float getCapacity(Affinity affinity) {
        return this.tile.getCapacity(affinity);
    }

    public float getChargeRate() {
        return ((DataSlot)this.dataSlots.get(9)).get() / 100.0F * 20.0F;
    }

    public float getDispersalRate() {
        return ((DataSlot)this.dataSlots.get(11)).get() / 100.0F * 20.0F;
    }

    public float getDispersalRadius() {
        return ((DataSlot)this.dataSlots.get(10)).get() / 100.0F;
    }

    public void toggleShareTeam() {
        DataSlot dataSlot = (DataSlot)this.dataSlots.get(0);
        if (dataSlot.get() == 1) {
            dataSlot.set(0);
        } else {
            dataSlot.set(1);
        }
    }

    public void toggleShareFaction() {
        DataSlot dataSlot = (DataSlot)this.dataSlots.get(1);
        if (dataSlot.get() == 1) {
            dataSlot.set(0);
        } else {
            dataSlot.set(1);
        }
    }

    public void toggleSharePublic() {
        DataSlot dataSlot = (DataSlot)this.dataSlots.get(2);
        if (dataSlot.get() == 1) {
            dataSlot.set(0);
        } else {
            dataSlot.set(1);
        }
    }

    @Nullable
    public IFaction getShareFaction() {
        return this.tile.getPlacedByFaction();
    }

    @Nullable
    public String getShareTeam() {
        return this.tile.getPlacedByTeam();
    }

    @Nullable
    public String getPlacedByPlayerName() {
        return this.tile.getPlacedByPlayerName();
    }

    public boolean supplies(Affinity affinity) {
        return this.tile.supplies(affinity);
    }
}
