package com.mna.items.artifice;


import net.minecraft.world.item.Item;
import com.mna.api.items.ChargeableItem;
import com.mna.items.artifice.curio.IPreEnchantedItem;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.level.Level;

public class WitherguardAmulet extends ChargeableItem implements IPreEnchantedItem<WitherguardAmulet> {
    public WitherguardAmulet(Properties properties, float maxMana) {
        super(properties, maxMana);
    }

    @Override
    protected boolean tickEffect(ItemStack stack, Player player, Level world, int slot, float mana, boolean selected) {
        if (player.getEffect(MobEffects.WITHER) != null) {
            player.removeEffectNoUpdate(MobEffects.WITHER);
            return true;
        } else {
            return false;
        }
    }
}
