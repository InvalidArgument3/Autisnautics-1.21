package com.mna.items;

import com.mna.entities.EntityInit;
import com.mna.entities.WandClone;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public class WandOfCloning extends Item {
    public WandOfCloning() {
        super(new Properties().stacksTo(1));
    }

    public InteractionResultHolder<ItemStack> use(Level worldIn, Player playerIn, InteractionHand handIn) {
        ItemStack stack = playerIn.getItemInHand(handIn);
        if (!worldIn.isClientSide) {
            playerIn.onEquippedItemBroken(stack.getItem(), handIn == InteractionHand.MAIN_HAND ? net.minecraft.world.entity.EquipmentSlot.MAINHAND : net.minecraft.world.entity.EquipmentSlot.OFFHAND);
            stack.shrink(1);
            double dist = 3.0;
            double vOffset = 1.0;
            Vec3 spawnPos = playerIn.position().add(0.0, vOffset, 0.0).add(playerIn.getLookAngle().normalize().scale(dist));
            WandClone ewc = new WandClone(EntityInit.WAND_CLONE.get(), worldIn);
            ewc.absMoveTo(spawnPos.x, spawnPos.y, spawnPos.z, playerIn.yHeadRot, playerIn.getXRot());
            worldIn.addFreshEntity(ewc);
        }

        return InteractionResultHolder.success(stack);
    }
}
