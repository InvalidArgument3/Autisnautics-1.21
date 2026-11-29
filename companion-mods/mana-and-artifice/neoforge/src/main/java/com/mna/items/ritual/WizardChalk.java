package com.mna.items.ritual;


import net.minecraft.world.item.Item;
import com.mna.api.items.TieredItem;
import com.mna.blocks.BlockInit;
import com.mna.blocks.ritual.ChalkRuneBlock;
import java.util.List;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import com.mna.port.ItemHelper;

public class WizardChalk extends TieredItem {
    public WizardChalk() {
        super(new Properties().durability(150));
    }

    public boolean canApplyAtEnchantingTable(ItemStack stack, Enchantment enchantment) {
        return false;
    }

    public int getEnchantmentValue(ItemStack stack) {
        return 0;
    }

    public boolean isBookEnchantable(ItemStack stack, ItemStack book) {
        return false;
    }

    public boolean isEnchantable(ItemStack p_77616_1_) {
        return false;
    }

    public InteractionResult useOn(UseOnContext context) {
        if (!context.getLevel().isClientSide()) {
            if (context.getLevel().getBlockState(context.getClickedPos()).isFaceSturdy(context.getLevel(), context.getClickedPos(), Direction.UP)
                && context.getLevel().isEmptyBlock(context.getClickedPos().above())) {
                context.getLevel()
                    .setBlockAndUpdate(
                        context.getClickedPos().above(),
                        (BlockState)((BlockState)((BlockState)BlockInit.CHALK_RUNE
                                    .get()
                                    .defaultBlockState()
                                    .setValue(ChalkRuneBlock.RUNEINDEX, (int)Math.floor(Math.random() * (ChalkRuneBlock.RUNEINDEX.getPossibleValues().size() - 1))))
                                .setValue(ChalkRuneBlock.METAL, false))
                            .setValue(ChalkRuneBlock.ACTIVATED, false)
                    );
                context.getItemInHand().hurtAndBreak(1, context.getPlayer(), net.minecraft.world.entity.LivingEntity.getSlotForHand(context.getHand()));
                return InteractionResult.SUCCESS;
            } else {
                return InteractionResult.FAIL;
            }
        } else {
            return InteractionResult.SUCCESS;
        }
    }

    public void appendHoverText(ItemStack stack, net.minecraft.world.item.Item.TooltipContext worldIn, List<Component> tooltip, TooltipFlag flagIn) {
        int usesRemaining = stack.getMaxDamage() - stack.getDamageValue();
        tooltip.add(Component.translatable("item.mna.wizard_chalk_uses", new Object[]{usesRemaining}));
    }
}
