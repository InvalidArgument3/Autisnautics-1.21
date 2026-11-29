package com.mna.items.sorcery;


import net.minecraft.world.item.Item;
import com.mna.api.items.INoSoulsRecharge;
import com.mna.api.items.ManaBatteryItem;
import net.minecraft.world.item.Item.Properties;

public class ItemManaGem extends ManaBatteryItem implements INoSoulsRecharge {
    public ItemManaGem(Properties properties, float maxMana) {
        super(properties, maxMana);
    }
}
