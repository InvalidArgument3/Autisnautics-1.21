package com.mna.items.artifice;


import net.minecraft.world.item.Item;
import java.util.ArrayList;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;

public class FortuneRing extends SpellModifierRing {
    private final ArrayList<Enchantment> allowedEnchantments = new ArrayList<>();

    public FortuneRing(Properties properties, float maxMana) {
        super(properties, maxMana);
    }

    @Override
    public boolean isEnchantable(ItemStack stack) {
        return false;
    }

        public boolean canApplyAtEnchantingTable(ItemStack stack, Enchantment enchantment) {
        return this.getAllowedEnchantments().contains(enchantment);
    }

    @Override
    public boolean isBookEnchantable(ItemStack stack, ItemStack book) {
        return false;
    }

    private ArrayList<Enchantment> getAllowedEnchantments() {
        if (this.allowedEnchantments.size() == 0) {
            Enchantment fortune = com.mna.port.Enchants.value(Enchantments.FORTUNE);
            if (fortune != null) {
                this.allowedEnchantments.add(fortune);
            }
        }

        return this.allowedEnchantments;
    }
}
