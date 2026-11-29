package com.mna.enchantments.base;

import com.mna.api.spells.attributes.Attribute;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.enchantment.Enchantment;

public abstract class ModifierEnchantment extends MAEnchantmentBase {
    public final Attribute boost;
    public final int bonusStepsPerLevel;

    protected ModifierEnchantment(Attribute boost, int bonusStepsPerLevel, Rarity rarityIn, Object typeIn, EquipmentSlot[] slots) {
        super(rarityIn, typeIn, slots);
        this.boost = boost;
        this.bonusStepsPerLevel = bonusStepsPerLevel;
    }

    protected boolean checkCompatibility(Enchantment pOther) {
        return true;
    }
}
