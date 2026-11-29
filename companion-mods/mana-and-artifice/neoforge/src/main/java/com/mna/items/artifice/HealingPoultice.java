package com.mna.items.artifice;


import net.minecraft.world.item.Item;
import com.mna.api.items.TieredItem;
import com.mna.effects.EffectInit;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.level.Level;
import com.mna.port.Effects;

public class HealingPoultice extends TieredItem {
    public HealingPoultice() {
        super(new Properties().stacksTo(16));
    }

    @Override
    public int getUseDuration(ItemStack p_77626_1_, net.minecraft.world.entity.LivingEntity entity) {
        return 20;
    }

    public UseAnim getUseAnimation(ItemStack p_77661_1_) {
        return UseAnim.BOW;
    }

    public boolean canContinueUsing(ItemStack oldStack, ItemStack newStack) {
        return true;
    }

    public ItemStack finishUsingItem(ItemStack stack, Level world, LivingEntity living) {
        living.getPersistentData().remove("bind_wounds_last_pos");
        if (world.isClientSide) {
            return stack;
        }

        stack.shrink(1);
        if (living instanceof Player) {
            ((Player)living).getCooldowns().addCooldown(this, 40);
        }

        living.addEffect(new MobEffectInstance(Effects.holder(EffectInit.BIND_WOUNDS.get()), 600, 0));
        return stack;
    }

    public InteractionResultHolder<ItemStack> use(Level world, Player player, InteractionHand hand) {
        ItemStack itemstack = player.getItemInHand(hand);
        player.startUsingItem(hand);
        return InteractionResultHolder.consume(itemstack);
    }
}
