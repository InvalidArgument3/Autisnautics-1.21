package com.mna.enchantments;

import com.mna.enchantments.base.MAEnchantmentBase;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;

public class ManaRepair extends MAEnchantmentBase {
    public ManaRepair() {
        super(Rarity.UNCOMMON, null, EquipmentSlot.values());
    }

    public boolean canEnchant(ItemStack stack) {
        return stack.isDamageableItem() && stack.isRepairable();
    }
}
