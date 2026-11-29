package com.mna.api.events;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.Event;

public class RuneforgeEnchantEvent extends Event implements net.neoforged.bus.api.ICancellableEvent {
    private ItemStack output;
    private Player crafter;

    public RuneforgeEnchantEvent(ItemStack output, Player crafter) {
        this.output = output;
        this.crafter = crafter;
    }

    public ItemStack getOutput() {
        return this.output;
    }

    public Player getCrafter() {
        return this.crafter;
    }
}
