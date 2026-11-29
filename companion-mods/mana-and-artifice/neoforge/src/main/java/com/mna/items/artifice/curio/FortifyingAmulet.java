package com.mna.items.artifice.curio;


import net.minecraft.world.item.Item;
import com.mna.api.items.ChargeableItem;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.level.Level;

public class FortifyingAmulet extends ChargeableItem {
    public FortifyingAmulet(float maxMana) {
        super(new Properties().stacksTo(1).setNoRepair(), maxMana);
    }

    @Override
    protected float manaPerRechargeTick() {
        return 10.0F;
    }

    @Override
    protected boolean tickEffect(ItemStack stack, Player player, Level world, int slot, float mana, boolean selected) {
        return false;
    }

    public boolean isFoil(ItemStack pStack) {
        return this.getMana(pStack) == this.getMaxMana();
    }
}
