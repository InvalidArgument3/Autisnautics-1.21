package com.mna.enchantments.staves;

import com.mna.enchantments.base.MADamageEnchantmentBase;
import com.mna.enchantments.framework.EnchantmentEnumExtender;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.Rarity;

public class Bludgeoning extends MADamageEnchantmentBase {
    public Bludgeoning() {
        super(Rarity.COMMON, 0, new EquipmentSlot[]{EquipmentSlot.MAINHAND, EquipmentSlot.OFFHAND});
    }

    public boolean canEnchant(ItemStack stack) {
        return EnchantmentEnumExtender.Staves().canEnchant(stack.getItem());
    }

    public int getMinLevel() {
        return 1;
    }

    public int getMaxLevel() {
        return 5;
    }

    public boolean checkCompatibility(Enchantment pEnch) {
        return true;
    }
}
