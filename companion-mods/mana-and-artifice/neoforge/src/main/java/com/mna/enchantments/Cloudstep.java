package com.mna.enchantments;

import com.mna.capabilities.playerdata.magic.PlayerMagicProvider;
import com.mna.enchantments.base.MAEnchantmentBase;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.Rarity;
import com.mna.port.capabilities.Opt;
import com.mna.port.capabilities.Opt;

public class Cloudstep extends MAEnchantmentBase {
    public Cloudstep(Rarity rarityIn) {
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
        return 3;
    }

    public static void apply(Player source, int enchantmentLevel) {
        if (!source.isInWater()) {
            Opt.of(PlayerMagicProvider.get(source)).ifPresent(m -> {
                if (m.getAirJumps() < enchantmentLevel + 1 && source.noJumpDelay == 0) {
                    m.incrementAirJumps(source);
                    source.jumpFromGround();
                }
            });
        }
    }
}
