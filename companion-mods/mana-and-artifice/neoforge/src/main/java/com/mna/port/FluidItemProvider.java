package com.mna.port;

import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandlerItem;

/** What a 1.20.1 item expressed by overriding {@code initCapabilities}: its fluid item handler. */
public interface FluidItemProvider {

    IFluidHandlerItem getFluidHandler(ItemStack stack);
}
