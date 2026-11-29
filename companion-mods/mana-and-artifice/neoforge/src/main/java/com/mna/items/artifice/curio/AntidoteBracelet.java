package com.mna.items.artifice.curio;


import net.minecraft.world.item.Item;
import com.mna.api.items.ChargeableItem;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.level.Level;
import top.theillusivec4.curios.api.CuriosApi;
import com.mna.port.Curios;
import com.mna.port.ItemHelper;

public class AntidoteBracelet extends ChargeableItem implements IPreEnchantedItem<AntidoteBracelet> {
    public AntidoteBracelet() {
        super(new Properties().setNoRepair().rarity(Rarity.UNCOMMON), 60.0F);
    }

    @Override
    protected boolean tickEffect(ItemStack stack, Player player, Level world, int slot, float mana, boolean selected) {
        if (player.getEffect(MobEffects.POISON) != null) {
            Curios.findFirstCurio(player, this).ifPresent(t -> {
                player.removeEffectNoUpdate(MobEffects.POISON);
                ItemHelper.hurtAndBreak(t.stack(), 1, player, damager -> Curios.onBrokenCurio(t.slotContext()));
            });
            return true;
        } else {
            return false;
        }
    }
}
