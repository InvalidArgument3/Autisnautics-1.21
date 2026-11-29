package com.mna.enchantments;

import com.mna.enchantments.base.MAEnchantmentBase;
import com.mna.enchantments.framework.EnchantmentEnumExtender;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;

public class Beheading extends MAEnchantmentBase {
    public Beheading() {
        super(Rarity.EPIC, EnchantmentEnumExtender.StaffOrWeapon(), new EquipmentSlot[]{EquipmentSlot.MAINHAND, EquipmentSlot.OFFHAND});
    }

    public int getMinLevel() {
        return 1;
    }

    public int getMaxLevel() {
        return 5;
    }

    public boolean canEnchant(ItemStack stack) {
        return EnchantmentEnumExtender.StaffOrWeapon().canEnchant(stack.getItem());
    }
}
