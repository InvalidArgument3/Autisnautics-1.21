package com.mna.port;

import net.minecraft.world.item.ItemStack;
import top.theillusivec4.curios.api.type.capability.ICurio;

/**
 * What a 1.20.1 item expressed by overriding {@code initCapabilities}: the curio it exposes.
 * Registered on the mod bus for every M&A item in {@code CapabilitiesInit}.
 */
public interface CurioItemProvider {

    ICurio getCurio(ItemStack stack);
}
