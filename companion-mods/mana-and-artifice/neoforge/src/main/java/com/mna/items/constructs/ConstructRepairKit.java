package com.mna.items.constructs;


import net.minecraft.world.item.Item;
import com.mna.api.entities.construct.IConstruct;
import com.mna.api.items.TieredItem;
import com.mna.tools.math.MathUtils;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Item.Properties;
import com.mna.port.ItemHelper;

public class ConstructRepairKit extends TieredItem {
    public ConstructRepairKit() {
        super(new Properties().setNoRepair().durability(10));
    }

    public InteractionResult interactLivingEntity(ItemStack pStack, Player pPlayer, LivingEntity pInteractionTarget, InteractionHand pUsedHand) {
        if (pPlayer.getCooldowns().isOnCooldown(this)) {
            return InteractionResult.PASS;
        }

        if (pInteractionTarget instanceof IConstruct<?> construct) {
            construct.asEntity().heal(20.0F);
            if (!pPlayer.level().isClientSide()) {
                ItemHelper.hurtAndBreak(pStack, 1, pPlayer, is -> {});
                pPlayer.getCooldowns().addCooldown(this, 100);
                pPlayer.level()
                    .playSound(
                        null,
                        pPlayer.getX(),
                        pPlayer.getY(),
                        pPlayer.getZ(),
                        SoundEvents.ARMOR_EQUIP_NETHERITE,
                        SoundSource.PLAYERS,
                        1.0F,
                        MathUtils.RandomBetween(0.9F, 1.1F)
                    );
                return InteractionResult.CONSUME;
            }
        }

        return InteractionResult.PASS;
    }
}
