package com.mna.enchantments.base;

import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.Rarity;

public abstract class MADamageEnchantmentBase extends MAEnchantmentBase {
    protected MADamageEnchantmentBase(Rarity rarityIn, int typeIn, EquipmentSlot[] slots) {
        super(rarityIn, slots);
    }
}
