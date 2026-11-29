package com.mna.enchantments;

import com.mna.enchantments.base.MAEnchantmentBase;
import com.mna.items.artifice.SpectralElytra;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;

public class ExperienceToSouls extends MAEnchantmentBase {
    public ExperienceToSouls() {
        super(Rarity.UNCOMMON, null, new EquipmentSlot[]{EquipmentSlot.CHEST, EquipmentSlot.FEET, EquipmentSlot.HEAD, EquipmentSlot.LEGS});
    }

    public boolean canEnchant(ItemStack stack) {
        return stack.getItem() instanceof ArmorItem || stack.getItem() instanceof SpectralElytra;
    }

    public int getMaxLevel() {
        return 3;
    }

    public int getMinLevel() {
        return 1;
    }
}
