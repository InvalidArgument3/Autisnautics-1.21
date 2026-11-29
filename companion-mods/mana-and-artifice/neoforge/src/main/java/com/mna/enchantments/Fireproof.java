package com.mna.enchantments;

import com.mna.enchantments.base.MAEnchantmentBase;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;

public class Fireproof extends MAEnchantmentBase {
    public Fireproof() {
        super(Rarity.UNCOMMON, null, new EquipmentSlot[0]);
    }

    public boolean canEnchant(ItemStack p_92089_1_) {
        return true;
    }
}
