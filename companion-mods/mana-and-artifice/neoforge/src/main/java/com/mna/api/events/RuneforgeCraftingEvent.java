package com.mna.api.events;

import com.mna.api.recipes.IRuneforgeRecipe;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.Event;

public class RuneforgeCraftingEvent extends Event implements net.neoforged.bus.api.ICancellableEvent {
    private ItemStack output;
    private Player crafter;
    private IRuneforgeRecipe recipe;

    public RuneforgeCraftingEvent(IRuneforgeRecipe recipe, ItemStack output, Player crafter) {
        this.recipe = recipe;
        this.output = output;
        this.crafter = crafter;
    }

    public ItemStack getOutput() {
        return this.output;
    }

    public Player getCrafter() {
        return this.crafter;
    }

    public IRuneforgeRecipe getRecipe() {
        return this.recipe;
    }
}
