package com.mna.items.ritual;


import net.minecraft.world.item.Item;
import com.mna.api.affinity.Affinity;
import com.mna.api.items.TieredItem;
import net.minecraft.world.item.Item.Properties;

public class Mote extends TieredItem {
    private final Affinity relatedAffinity;

    public Mote(Affinity related, Properties itemProperties) {
        super(itemProperties);
        this.relatedAffinity = related;
    }

    public Affinity getRelatedAffinity() {
        return this.relatedAffinity;
    }
}
