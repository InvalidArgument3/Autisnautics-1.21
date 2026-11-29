package com.mna.gui.containers.providers;

import com.mna.gui.containers.item.ContainerAreaAdjust;
import net.minecraft.network.chat.Component;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;

public class NamedAreaAdjust implements MenuProvider {
    public AbstractContainerMenu createMenu(int pContainerId, Inventory pPlayerInventory, Player pPlayer) {
        return new ContainerAreaAdjust(pContainerId, pPlayerInventory);
    }

    public Component getDisplayName() {
        return Component.literal("");
    }
}
