package com.mna.port;

import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.IItemHandler;

/** What a 1.20.1 item expressed by overriding {@code initCapabilities}: its item handler. */
public interface ContainerItemProvider {

    IItemHandler getItemHandler(ItemStack stack);
}
