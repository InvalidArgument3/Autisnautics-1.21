package com.mna.enchantments.base;

import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;

public abstract class MAEnchantmentBase {
    protected MAEnchantmentBase(Rarity rarityIn, Object typeIn, EquipmentSlot[] slots) {
    }

    protected MAEnchantmentBase(Rarity rarityIn, EquipmentSlot[] slots) {
    }

    public boolean isDiscoverable() {
        return false;
    }

    public boolean isTradeable() {
        return false;
    }

    public boolean isAllowedOnBooks() {
        return false;
    }

    public boolean canApplyAtEnchantingTable(ItemStack stack) {
        return false;
    }

    public boolean isTreasureOnly() {
        return false;
    }

    public boolean isCurse() {
        return false;
    }
}
