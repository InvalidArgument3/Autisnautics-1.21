package com.mna.enchantments;

import com.mna.blocks.BlockInit;
import com.mna.blocks.sorcery.TransitoryTileBlock;
import com.mna.capabilities.playerdata.magic.PlayerMagicProvider;
import com.mna.enchantments.base.MAEnchantmentBase;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.level.block.state.BlockState;
import org.apache.commons.lang3.mutable.MutableBoolean;
import com.mna.port.capabilities.Opt;
import com.mna.port.capabilities.Opt;

public class TransitoryStep extends MAEnchantmentBase {
    private static final float BLOCK_MANA_COST = 10.0F;

    public TransitoryStep(Rarity rarityIn) {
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
        return 1;
    }

    public boolean apply(Player source, int enchantmentLevel) {
        MutableBoolean success = new MutableBoolean(false);
        BlockPos target = source.blockPosition().below().relative(source.getMotionDirection());
        if (source.level().isEmptyBlock(target) && source.onGround() && !source.isShiftKeyDown()) {
            Opt.of(PlayerMagicProvider.get(source)).ifPresent(m -> {
                if (m.getCastingResource().hasEnoughAbsolute(source, 10.0F)) {
                    m.getCastingResource().consume(source, 10.0F);
                    source.level().setBlockAndUpdate(target, (BlockState)BlockInit.TRANSITORY_TILE.get().defaultBlockState().setValue(TransitoryTileBlock.DURATION, 1));
                    source.level().scheduleTick(target, BlockInit.TRANSITORY_TILE.get(), 20);
                    success.setTrue();
                }
            });
        }

        return success.booleanValue();
    }
}
