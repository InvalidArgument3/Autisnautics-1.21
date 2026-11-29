package com.mna.capabilities;

import com.mna.ManaAndArtifice;
import com.mna.items.ItemInit;
import com.mna.port.ContainerItemProvider;
import com.mna.port.CurioItemProvider;
import com.mna.port.FluidItemProvider;
import com.mna.port.RegistryObject;
import net.minecraft.world.item.Item;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.common.EventBusSubscriber.Bus;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import top.theillusivec4.curios.api.CuriosCapability;

/**
 * 1.20.1 registered its custom capabilities through AttachCapabilitiesEvent and each item handed back
 * an provider from {@code initCapabilities}. NeoForge 1.21.1 has neither: per-object state is in
 * {@link MAttachments}, and the remaining "real" capabilities are registered here on the mod bus.
 */
@EventBusSubscriber(modid = "mna", bus = Bus.MOD)
public class CapabilitiesInit {

    @SubscribeEvent
    public static void registerCaps(RegisterCapabilitiesEvent event) {
        for (RegistryObject<Item> holder : ItemInit.ITEMS.getEntries()) {
            Item item = holder.get();
            if (item instanceof CurioItemProvider curio) {
                event.registerItem(CuriosCapability.ITEM, (stack, context) -> curio.getCurio(stack), item);
            }
            if (item instanceof FluidItemProvider fluid) {
                event.registerItem(Capabilities.FluidHandler.ITEM, (stack, context) -> fluid.getFluidHandler(stack), item);
            }
            if (item instanceof ContainerItemProvider container) {
                event.registerItem(Capabilities.ItemHandler.ITEM, (stack, context) -> container.getItemHandler(stack), item);
            }
        }
        ManaAndArtifice.LOGGER.info("M&A -> Capabilities Registered");
    }
}
