package com.mna.enchantments;

import com.mna.enchantments.base.MAEnchantmentBase;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.Rarity;

public class Bouncing extends MAEnchantmentBase {
    public Bouncing(Rarity rarityIn) {
        super(rarityIn, null, new EquipmentSlot[]{EquipmentSlot.FEET});
    }

    public boolean canEnchant(ItemStack pStack) {
        return (pStack.getItem() instanceof net.minecraft.world.item.ArmorItem a && a.getEquipmentSlot() == net.minecraft.world.entity.EquipmentSlot.FEET);
    }

    protected boolean checkCompatibility(Enchantment ench) {
        return true;
    }

    public int getMinLevel() {
        return 1;
    }

    public int getMaxLevel() {
        return 1;
    }
}
