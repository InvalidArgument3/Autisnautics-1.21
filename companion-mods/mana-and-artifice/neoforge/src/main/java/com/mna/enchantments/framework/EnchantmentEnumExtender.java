package com.mna.enchantments.framework;

import com.mna.items.sorcery.MagicStaff;
import java.util.function.Predicate;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.SwordItem;

public class EnchantmentEnumExtender {
    @FunctionalInterface
    public interface Category {
        boolean canEnchant(Item item);
    }

    private static final Category STAFF_OR_WEAPON = i -> i instanceof MagicStaff || i instanceof SwordItem;
    private static final Category STAVES = i -> i instanceof MagicStaff;

    public static Category StaffOrWeapon() {
        return STAFF_OR_WEAPON;
    }

    public static Category Staves() {
        return STAVES;
    }
}
