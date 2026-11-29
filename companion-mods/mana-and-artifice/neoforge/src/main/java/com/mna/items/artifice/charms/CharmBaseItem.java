package com.mna.items.artifice.charms;


import net.minecraft.world.item.Item;
import com.mna.api.items.TieredItem;
import com.mna.tools.InventoryUtilities;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.item.enchantment.Enchantment;
import net.neoforged.neoforge.items.wrapper.InvWrapper;
import com.mna.port.ItemHelper;

public abstract class CharmBaseItem extends TieredItem {
    public CharmBaseItem(Properties itemProperties) {
        super(itemProperties);
    }

    public CharmBaseItem() {
        super(new Properties().setNoRepair().stacksTo(1).durability(1));
    }

    public boolean consume(ServerPlayer player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (stack.getItem() != this) {
            return false;
        }

        stack.hurtAndBreak(1, player, net.minecraft.world.entity.LivingEntity.getSlotForHand(hand));
        return stack.isEmpty() || player.isCreative();
    }

    public boolean consume(ServerPlayer player) {
        return InventoryUtilities.removeItemFromInventory(new ItemStack(this), true, true, new InvWrapper(player.getInventory()));
    }

    public boolean canApplyAtEnchantingTable(ItemStack stack, Enchantment enchantment) {
        return false;
    }

    public int getEnchantmentValue(ItemStack stack) {
        return 0;
    }

    public boolean isEnchantable(ItemStack p_77616_1_) {
        return false;
    }

    public boolean isBookEnchantable(ItemStack stack, ItemStack book) {
        return false;
    }
}
