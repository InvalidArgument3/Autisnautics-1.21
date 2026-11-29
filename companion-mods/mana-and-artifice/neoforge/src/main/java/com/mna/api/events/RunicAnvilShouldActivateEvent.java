package com.mna.api.events;

import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.Event;

public class RunicAnvilShouldActivateEvent extends Event {
    public final ItemStack pattern;
    public final ItemStack material;
    private boolean allow = false;

    public RunicAnvilShouldActivateEvent(ItemStack pattern, ItemStack material) {
        this.pattern = pattern.copy();
        this.material = material.copy();
    }

    public void setAllow(boolean allow) {
        this.allow = allow;
    }

    public boolean isAllowed() {
        return this.allow;
    }
}
