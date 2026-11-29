package com.mna.items.runes;

import com.mna.blocks.BlockInit;
import com.mna.blocks.ritual.ChalkRuneBlock;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

public class MetalRitualRune extends Rune {
    public InteractionResult useOn(UseOnContext context) {
        if (!context.getLevel().getBlockState(context.getClickedPos()).isFaceSturdy(context.getLevel(), context.getClickedPos(), Direction.UP)
            || !context.getLevel().isEmptyBlock(context.getClickedPos().above()) && !context.getLevel().isWaterAt(context.getClickedPos().above())) {
            return InteractionResult.FAIL;
        }

        context.getLevel()
            .setBlockAndUpdate(
                context.getClickedPos().above(),
                (BlockState)((BlockState)((BlockState)((BlockState)BlockInit.CHALK_RUNE
                                .get()
                                .defaultBlockState()
                                .setValue(ChalkRuneBlock.RUNEINDEX, (int)Math.floor(Math.random() * (ChalkRuneBlock.RUNEINDEX.getPossibleValues().size() - 1))))
                            .setValue(ChalkRuneBlock.METAL, true))
                        .setValue(ChalkRuneBlock.ACTIVATED, false))
                    .setValue(BlockStateProperties.WATERLOGGED, context.getLevel().isWaterAt(context.getClickedPos().above()))
            );
        context.getItemInHand().shrink(1);
        return InteractionResult.SUCCESS;
    }
}
