package com.mna.enchantments.framework;

import com.mna.items.base.IManaRepairable;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.common.EventBusSubscriber.Bus;

@EventBusSubscriber(modid = "mna", bus = Bus.GAME)
public class EnchantmentEventHandler {
    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        Inventory inv = event.getEntity().getInventory();
        int numSlots = event.getEntity().getInventory().getContainerSize();

        for (int i = 0; i < numSlots; i++) {
            ItemStack invStack = inv.getItem(i);
            if (invStack.isRepairable() && invStack.getEnchantmentLevel(EnchantmentInit.MANA_REPAIR.asHolder()) > 0) {
                IManaRepairable.tickRepair(invStack, event.getEntity(), 0.25F, 0.01F, i);
            }
        }
    }
}
